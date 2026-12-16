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
		return "<div" + Html.styleAttr(StyleTheme.IMAGE_PLACEHOLDER) + ">"
				+ paragraph(StyleTheme.IMAGE_PLACEHOLDER_LABEL, label)
				+ paragraph(StyleTheme.IMAGE_PLACEHOLDER_GUIDE, guide(ref.fileName())) + "</div>";
	}

	/**
	 * Tistory 이미지 치환자를 넣는 방법. 치환자 문법 자체(대괄호와 ##)는 쓰지 않는다. Tistory가 안내 문구를 치환자로 읽을 수 있기
	 * 때문이다. width="100%"이면 이미지가 보이지 않는 이유는 docs/tistory-compat.md에 있다.
	 */
	static String guide(String fileName) {
		return fileName + "을(를) 사진 버튼으로 올리세요. 이 문구를 지우고, 생긴 이미지 코드 줄을 <p>와 </p>로 감싸 그 자리에 넣으세요. "
				+ "코드의 width=\"100%\"는 width=\"700\" height=\"400\"처럼 한 칸에 공백으로 이어 쓴 픽셀 값으로 바꾸세요. width=\"100%\"이면 이미지가 보이지 않습니다.";
	}

	private static String paragraph(String style, String text) {
		return "<p" + Html.styleAttr(style) + ">" + Html.escape(text) + "</p>";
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
