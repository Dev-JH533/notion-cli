package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

public final class ParagraphRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("paragraph");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		String text = RichTextRenderer.render(block.richText());
		String style = StyleTheme.color(block.data().path("color").asString("default"));
		String html = "<p" + Html.styleAttr(style) + ">" + (text.isEmpty() ? "&nbsp;" : text) + "</p>";
		if (!block.children().isEmpty()) {
			// 노션의 들여쓴 하위 블록
			html += "\n<div" + Html.styleAttr(StyleTheme.INDENT) + ">\n" + ctx.renderChildren(block) + "</div>";
		}
		return html;
	}

}
