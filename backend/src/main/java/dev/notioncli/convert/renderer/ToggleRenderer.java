package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

/** 토글 블록을 {@code <details><summary>}로 바꾼다. 형식은 토글 제목({@link HeadingRenderer})과 같다. */
public final class ToggleRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("toggle");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		String style = StyleTheme.color(block.data().path("color").asString("default"));
		return "<details>\n<summary" + Html.styleAttr(style) + ">" + RichTextRenderer.render(block.richText())
				+ "</summary>\n" + ctx.renderChildren(block) + "</details>";
	}

}
