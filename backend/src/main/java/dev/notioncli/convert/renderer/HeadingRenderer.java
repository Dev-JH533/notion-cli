package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

/** heading_1~3 → h2~h4. Tistory 글 제목이 h1 역할을 하므로 한 단계씩 내린다. */
public final class HeadingRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("heading_1", "heading_2", "heading_3");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		int level = Integer.parseInt(block.type().substring("heading_".length())) + 1;
		String style = StyleTheme.color(block.data().path("color").asString("default"));
		String heading = "<h" + level + Html.styleAttr(style) + ">" + RichTextRenderer.render(block.richText()) + "</h"
				+ level + ">";
		if (block.data().path("is_toggleable").asBoolean(false)) {
			return "<details>\n<summary>" + heading + "</summary>\n" + ctx.renderChildren(block) + "</details>";
		}
		return heading;
	}

}
