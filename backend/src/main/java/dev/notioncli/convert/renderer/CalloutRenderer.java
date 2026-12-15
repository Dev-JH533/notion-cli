package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;
import tools.jackson.databind.JsonNode;

/**
 * 콜아웃 블록을 배경색 박스 {@code <div>}로 바꾼다. 하위 블록은 박스 안에 넣는다.
 *
 * <p>
 * 아이콘은 이모지일 때만 넣는다. 파일·외부 이미지 아이콘은 주소가 만료되거나 외부에 의존하므로 생략한다(decisions/0003과 같은 이유).
 */
public final class CalloutRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("callout");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		String color = block.data().path("color").asString("default");
		StringBuilder sb = new StringBuilder("<div").append(Html.styleAttr(StyleTheme.CALLOUT + boxColor(color)))
			.append(">");
		String emoji = emojiOf(block.data().path("icon"));
		if (!emoji.isEmpty()) {
			sb.append("<span")
				.append(Html.styleAttr(StyleTheme.CALLOUT_ICON))
				.append(">")
				.append(Html.escape(emoji))
				.append("</span>");
		}
		sb.append(RichTextRenderer.render(block.richText()));
		if (!block.children().isEmpty()) {
			sb.append("\n<div")
				.append(Html.styleAttr(StyleTheme.CALLOUT_CHILDREN))
				.append(">\n")
				.append(ctx.renderChildren(block))
				.append("</div>");
		}
		return sb.append("</div>").toString();
	}

	/** 배경색이면 그 배경, 글자색이면 테두리와 글자색, default면 노션 기본 회색 배경. */
	private static String boxColor(String color) {
		if (color.endsWith("_background")) {
			return StyleTheme.color(color);
		}
		String fg = StyleTheme.color(color);
		return fg.isEmpty() ? StyleTheme.CALLOUT_DEFAULT_BACKGROUND : StyleTheme.CALLOUT_BORDER + fg;
	}

	private static String emojiOf(JsonNode icon) {
		return "emoji".equals(icon.path("type").asString("")) ? icon.path("emoji").asString("") : "";
	}

}
