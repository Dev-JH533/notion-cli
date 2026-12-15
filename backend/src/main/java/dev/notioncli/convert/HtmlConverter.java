package dev.notioncli.convert;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.notioncli.convert.renderer.DividerRenderer;
import dev.notioncli.convert.renderer.HeadingRenderer;
import dev.notioncli.convert.renderer.ImageRenderer;
import dev.notioncli.convert.renderer.ParagraphRenderer;
import dev.notioncli.notion.model.Block;

/**
 * 블록 트리를 Tistory HTML 모드용 HTML로 바꾼다.
 *
 * <p>
 * Spring과 Notion API에 의존하지 않는 순수 변환기다. 같은 입력이면 항상 같은 출력을 내야 한다 (golden 테스트가 이것을 전제로 한다).
 */
public final class HtmlConverter {

	private final Map<String, BlockRenderer> renderers = new HashMap<>();

	public HtmlConverter(List<BlockRenderer> renderers) {
		for (BlockRenderer r : renderers) {
			for (String type : r.types()) {
				if (this.renderers.put(type, r) != null) {
					throw new IllegalStateException("블록 유형에 변환기가 두 개 등록되었습니다: " + type);
				}
			}
		}
	}

	public static HtmlConverter withDefaultRenderers() {
		return new HtmlConverter(
				List.of(new ParagraphRenderer(), new HeadingRenderer(), new DividerRenderer(), new ImageRenderer()));
	}

	/** 등록된 블록 type 이름. docs/block-mapping.md의 ✅ 목록과 같아야 한다. */
	public Set<String> supportedTypes() {
		return Set.copyOf(this.renderers.keySet());
	}

	public ConversionResult convert(List<Block> blocks) {
		RenderContext ctx = new RenderContext(this);
		String html = renderBlocks(blocks, ctx);
		return new ConversionResult(html, ctx.images(), ctx.warnings());
	}

	String renderBlocks(List<Block> blocks, RenderContext ctx) {
		StringBuilder sb = new StringBuilder();
		for (Block block : blocks) {
			BlockRenderer renderer = this.renderers.get(block.type());
			if (renderer == null) {
				ctx.warn("지원하지 않는 블록을 건너뛰었습니다: " + block.type() + " (" + block.id() + ")");
				continue;
			}
			sb.append(renderer.render(block, ctx)).append('\n');
		}
		return sb.toString();
	}

}
