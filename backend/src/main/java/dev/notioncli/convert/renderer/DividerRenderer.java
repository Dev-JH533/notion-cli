package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.notion.model.Block;

public final class DividerRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("divider");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		return "<hr>";
	}

}
