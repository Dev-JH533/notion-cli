package dev.notioncli.convert;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.notioncli.convert.renderer.BookmarkRenderer;
import dev.notioncli.convert.renderer.CalloutRenderer;
import dev.notioncli.convert.renderer.CodeRenderer;
import dev.notioncli.convert.renderer.DividerRenderer;
import dev.notioncli.convert.renderer.HeadingRenderer;
import dev.notioncli.convert.renderer.ImageRenderer;
import dev.notioncli.convert.renderer.ListItemRenderer;
import dev.notioncli.convert.renderer.ParagraphRenderer;
import dev.notioncli.convert.renderer.QuoteRenderer;
import dev.notioncli.convert.renderer.SyncedBlockRenderer;
import dev.notioncli.convert.renderer.TableRenderer;
import dev.notioncli.convert.renderer.ToDoRenderer;
import dev.notioncli.convert.renderer.ToggleRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

/**
 * 블록 트리를 Tistory HTML 모드용 HTML로 바꾼다.
 *
 * <p>
 * Spring과 Notion API에 의존하지 않는 순수 변환기다. 같은 입력이면 항상 같은 출력을 내야 한다 (golden 테스트가 이것을 전제로 한다).
 */
public final class HtmlConverter {

	/** 연속으로 나오면 하나의 목록 태그로 묶는 블록 type과 그 태그. */
	private static final Map<String, String> LIST_CONTAINERS = Map.of("bulleted_list_item", "ul", "numbered_list_item",
			"ol");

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
		return new HtmlConverter(List.of(new ParagraphRenderer(), new HeadingRenderer(), new DividerRenderer(),
				new ImageRenderer(), new ListItemRenderer(), new QuoteRenderer(), new TableRenderer(),
				new CodeRenderer(), new CalloutRenderer(), new ToggleRenderer(), new ToDoRenderer(),
				new BookmarkRenderer(), new SyncedBlockRenderer()));
	}

	/** 등록된 블록 type 이름. docs/block-mapping.md의 ✅ 목록과 같아야 한다. */
	public Set<String> supportedTypes() {
		return Set.copyOf(this.renderers.keySet());
	}

	public ConversionResult convert(List<Block> blocks) {
		RenderContext ctx = new RenderContext(this);
		// 편집기에서 읽기 쉽게 블록마다 줄을 나누고 들여쓴다. 화면 모양은 바뀌지 않는다.
		String html = HtmlFormatter.format(renderBlocks(blocks, ctx));
		return new ConversionResult(html, ctx.images(), ctx.warnings());
	}

	String renderBlocks(List<Block> blocks, RenderContext ctx) {
		StringBuilder sb = new StringBuilder();
		String openList = null;
		for (Block block : blocks) {
			BlockRenderer renderer = this.renderers.get(block.type());
			String listTag = (renderer != null) ? LIST_CONTAINERS.get(block.type()) : null;
			// 같은 종류의 목록 항목이 이어지는 동안 하나의 <ul>/<ol> 안에 넣는다.
			if (openList != null && !openList.equals(listTag)) {
				sb.append("</").append(openList).append(">\n");
				openList = null;
			}
			if (renderer == null) {
				ctx.warn("지원하지 않는 블록을 건너뛰었습니다: " + block.type() + " (" + block.id() + ")");
				continue;
			}
			if (listTag != null && openList == null) {
				sb.append("<")
					.append(listTag)
					.append(Html.styleAttr(StyleTheme.list(listTag, ctx.listDepth())))
					.append(">\n");
				openList = listTag;
			}
			String html = renderer.render(block, ctx);
			// 경고를 남기고 건너뛴 블록(빈 문자열)은 빈 줄도 남기지 않는다.
			if (!html.isEmpty()) {
				sb.append(html).append('\n');
			}
		}
		if (openList != null) {
			sb.append("</").append(openList).append(">\n");
		}
		return sb.toString();
	}

}
