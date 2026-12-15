package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

/**
 * 목록 항목 하나를 {@code
 *
<li>}로 바꾼다. 연속된 항목을 {@code
 *
<ul>
 * }/{@code
 *
<ol>
 * }로 묶는 일은 {@link dev.notioncli.convert.HtmlConverter}가 한다. 하위 블록(중첩 목록 포함)은 {@code
 *
<li>} 안에 넣는다.
 */
public final class ListItemRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("bulleted_list_item", "numbered_list_item");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		String style = StyleTheme.color(block.data().path("color").asString("default"));
		StringBuilder sb = new StringBuilder("<li").append(Html.styleAttr(style))
			.append(">")
			.append(RichTextRenderer.render(block.richText()));
		if (!block.children().isEmpty()) {
			sb.append('\n').append(ctx.renderListItemChildren(block));
		}
		return sb.append("</li>").toString();
	}

}
