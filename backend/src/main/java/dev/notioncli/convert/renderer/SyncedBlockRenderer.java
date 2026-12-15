package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.notion.model.Block;

/**
 * 동기화 블록은 감싸는 태그 없이 하위 블록만 출력한다. 사본이면 {@code BlockTreeLoader}가 원본의 하위 블록을 children에 넣어
 * 둔다.
 */
public final class SyncedBlockRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("synced_block");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		if (block.children().isEmpty()) {
			ctx.warn("내용이 비어 있는 동기화 블록입니다. 원본 블록에 연결 권한이 있는지 확인하세요 (" + block.id() + ")");
			return "";
		}
		String html = ctx.renderChildren(block);
		// renderChildren은 블록마다 줄바꿈을 붙인다. 바깥 renderBlocks가 다시 붙이므로 마지막 하나를 뺀다.
		return html.endsWith("\n") ? html.substring(0, html.length() - 1) : html;
	}

}
