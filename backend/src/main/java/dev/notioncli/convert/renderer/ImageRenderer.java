package dev.notioncli.convert.renderer;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.regex.Pattern;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.ImageRef;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

/**
 * 이미지 블록을 번호가 붙은 자리표시 박스로 바꾼다(docs/decisions/0003). 실제 파일은 zip으로 내려받아 사용자가 Tistory에 직접
 * 올린다.
 */
public final class ImageRenderer implements BlockRenderer {

	private static final Pattern SVG_EXTENSION = Pattern.compile("\\.svg$", Pattern.CASE_INSENSITIVE);

	@Override
	public Set<String> types() {
		return Set.of("image");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		boolean external = "external".equals(block.data().path("type").asString());
		String url = block.data().path(external ? "external" : "file").path("url").asString("");
		String caption = RichTextRenderer.plain(block.caption());
		ImageRef ref = ctx.addImage(fileNameOf(url), url, external, caption);

		String label = "📷 [이미지 %02d] %s".formatted(ref.index(), ref.fileName());
		if (!caption.isEmpty()) {
			label += " — 캡션: " + caption;
		}
		return "<div" + Html.styleAttr(StyleTheme.IMAGE_PLACEHOLDER) + ">" + Html.escape(label) + "</div>";
	}

	static String fileNameOf(String url) {
		try {
			String path = URI.create(url).getPath();
			String name = URLDecoder.decode(path.substring(path.lastIndexOf('/') + 1), StandardCharsets.UTF_8);
			name = name.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
			// Tistory는 SVG 업로드를 받지 않는다. zip을 만들 때 PNG로 바꾸므로 본문 이름도 맞춘다 (decisions/0005).
			name = SVG_EXTENSION.matcher(name).replaceFirst(".png");
			return name.isBlank() ? "image.png" : name;
		}
		catch (IllegalArgumentException | NullPointerException e) {
			return "image.png";
		}
	}

}
