package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

/**
 * 북마크와 링크 미리보기를 테두리 박스 링크 카드로 바꾼다. 링크는 새 탭에서 열린다. Notion API는 URL과 캡션만 주므로 사이트 제목이나 미리보기
 * 이미지는 넣지 않는다. 변환 중에 외부 사이트에 접속하지 않아 출력이 결정적이다.
 */
public final class BookmarkRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("bookmark", "link_preview");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		String url = block.data().path("url").asString("");
		if (url.isBlank()) {
			ctx.warn("URL이 없는 " + block.type() + " 블록을 건너뛰었습니다 (" + block.id() + ")");
			return "";
		}
		StringBuilder sb = new StringBuilder("<div").append(Html.styleAttr(StyleTheme.LINK_CARD))
			.append("><div")
			.append(Html.styleAttr(StyleTheme.LINK_CARD_URL))
			.append(">🔗 <a href=\"")
			.append(Html.escape(url))
			.append("\" target=\"_blank\" rel=\"noopener noreferrer\">")
			.append(Html.escape(url))
			.append("</a></div>");
		String caption = RichTextRenderer.render(block.caption());
		if (!caption.isEmpty()) {
			sb.append("<div")
				.append(Html.styleAttr(StyleTheme.LINK_CARD_CAPTION))
				.append(">")
				.append(caption)
				.append("</div>");
		}
		return sb.append("</div>").toString();
	}

}
