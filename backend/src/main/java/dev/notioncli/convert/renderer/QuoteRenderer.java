package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

/** 인용 블록을 {@code <blockquote>}로 바꾼다. 하위 블록은 인용 안에 넣는다. */
public final class QuoteRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("quote");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		String style = StyleTheme.QUOTE + StyleTheme.color(block.data().path("color").asString("default"));
		StringBuilder sb = new StringBuilder("<blockquote").append(Html.styleAttr(style))
			.append(">")
			.append(RichTextRenderer.render(block.richText()));
		if (!block.children().isEmpty()) {
			sb.append('\n').append(ctx.renderChildren(block));
		}
		return sb.append("</blockquote>").toString();
	}

}
