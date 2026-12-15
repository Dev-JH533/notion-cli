package dev.notioncli.image;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import com.github.weisj.jsvg.SVGDocument;
import com.github.weisj.jsvg.parser.LoaderContext;
import com.github.weisj.jsvg.parser.SVGLoader;
import com.github.weisj.jsvg.parser.resources.ResourcePolicy;
import com.github.weisj.jsvg.view.FloatSize;

/**
 * SVG를 PNG로 바꾼다. Tistory 업로드 창이 SVG를 받지 않기 때문이다 (docs/decisions/0005).
 *
 * <p>
 * 고해상도 화면에서도 선명하도록 SVG 크기의 {@value #SCALE}배로 그린다. 긴 변이 {@value #MAX_SIDE}px를 넘으면 그만큼 줄인다.
 * SVG 안의 외부 파일이나 URL은 읽지 않는다.
 */
public final class SvgRasterizer {

	static final double SCALE = 2.0;

	static final int MAX_SIDE = 4096;

	/** 속성 형태: font-family="..." 또는 '...'. 따옴표 종류를 group(1)로 기억한다. */
	private static final Pattern FONT_ATTRIBUTE = Pattern.compile("font-family\\s*=\\s*([\"'])(.*?)\\1");

	/**
	 * CSS 형태: font-family: ... ; style 속성 안이면 값에 큰따옴표가 없고, {@code <style>} 안이면 따옴표로 감싼
	 * 이름이 올 수 있다. 값은 ; } " &lt; 앞에서 끝난다. 단, 따옴표로 감싼 이름은 통째로 값에 포함한다.
	 */
	private static final Pattern FONT_CSS = Pattern
		.compile("font-family\\s*:\\s*((?:\"[^\"<>;{}]*\"|'[^'<>;{}]*'|[^;}\"'<>])+)");

	private static final Pattern MONO_HINT = Pattern
		.compile("monospace|mono\\b|consolas|courier|menlo|monaco|d2coding|code");

	private static final Pattern SERIF_HINT = Pattern
		.compile("\\bserif\\b|times|georgia|garamond|batang|myeongjo|바탕|명조");

	private SvgRasterizer() {
	}

	/** Content-Type이나 URL 경로로 SVG인지 판단한다. */
	public static boolean isSvg(String url, String contentType) {
		if (contentType != null && contentType.toLowerCase(Locale.ROOT).startsWith("image/svg")) {
			return true;
		}
		if (url == null) {
			return false;
		}
		String path = url.split("[?#]", 2)[0].toLowerCase(Locale.ROOT);
		return path.endsWith(".svg");
	}

	/**
	 * {@code font-family} 값을 Java 논리 글꼴(sans-serif, serif, monospace) 하나로 바꾼다.
	 *
	 * <p>
	 * JSVG는 글꼴 목록에서 Java가 아는 첫 글꼴만 쓴다. Arial처럼 한글 글자가 없는 글꼴이 앞에 오면 한글이 □로 깨진다. 논리 글꼴은 한글
	 * 글꼴로 대체해 그리므로 한글이 깨지지 않는다. 원래 디자인 글꼴은 살리지 못한다.
	 *
	 * <p>
	 * 속성({@code font-family="..."}), style 속성, {@code <style>} 안의 CSS를 모두 바꾼다.
	 * {@code font:} 축약형은 바꾸지 않는다.
	 */
	static String normalizeFonts(String svg) {
		String result = replaceAll(FONT_ATTRIBUTE, svg,
				m -> "font-family=" + m.group(1) + genericFamily(m.group(2)) + m.group(1));
		return replaceAll(FONT_CSS, result, m -> "font-family:" + genericFamily(m.group(1)));
	}

	/** font-family 목록이 어떤 계열인지 보고 논리 글꼴 이름을 고른다. */
	static String genericFamily(String families) {
		String f = families.toLowerCase(Locale.ROOT);
		if (MONO_HINT.matcher(f).find()) {
			return "monospace";
		}
		if (!f.contains("sans") && SERIF_HINT.matcher(f).find()) {
			return "serif";
		}
		return "sans-serif";
	}

	private static String replaceAll(Pattern pattern, String input, Function<Matcher, String> replacer) {
		Matcher m = pattern.matcher(input);
		var sb = new StringBuilder();
		while (m.find()) {
			m.appendReplacement(sb, Matcher.quoteReplacement(replacer.apply(m)));
		}
		m.appendTail(sb);
		return sb.toString();
	}

	public static byte[] toPng(byte[] svg) {
		byte[] normalized = normalizeFonts(new String(svg, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
		LoaderContext context = LoaderContext.builder().externalResourcePolicy(ResourcePolicy.DENY_ALL).build();
		SVGDocument document = new SVGLoader().load(new ByteArrayInputStream(normalized), null, context);
		if (document == null) {
			throw new ImageDownloadException("SVG를 읽지 못했습니다.");
		}
		FloatSize size = document.size();
		if (!(size.width > 0 && size.height > 0)) {
			throw new ImageDownloadException("SVG 크기를 알 수 없습니다 (width, height, viewBox 없음).");
		}
		double scale = Math.min(SCALE, MAX_SIDE / Math.max(size.width, size.height));
		int width = Math.max(1, (int) Math.ceil(size.width * scale));
		int height = Math.max(1, (int) Math.ceil(size.height * scale));

		var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g.scale(scale, scale);
			document.render(null, g);
		}
		finally {
			g.dispose();
		}
		var out = new ByteArrayOutputStream();
		try {
			ImageIO.write(image, "png", out);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		return out.toByteArray();
	}

}
