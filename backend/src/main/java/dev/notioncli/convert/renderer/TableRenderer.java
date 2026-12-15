package dev.notioncli.convert.renderer;

import java.util.List;
import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;
import dev.notioncli.notion.model.RichText;
import tools.jackson.databind.JsonNode;

/**
 * 표 블록을 {@code
 *
<table>
 * }로 바꾼다. 행(table_row)은 표의 하위 블록으로 오며 여기서 함께 처리한다.
 *
 * <p>
 * has_column_header면 첫 행을, has_row_header면 각 행의 첫 칸을 {@code
 *
<th>}로 만든다. 병합 셀은 아직 지원하지 않으며 merged_cells가 있으면 경고를 남긴다.
 */
public final class TableRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("table");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		boolean columnHeader = block.data().path("has_column_header").asBoolean(false);
		boolean rowHeader = block.data().path("has_row_header").asBoolean(false);
		JsonNode merged = block.data().path("merged_cells");
		if (merged.isArray() && !merged.isEmpty()) {
			ctx.warn("표의 병합 셀은 지원하지 않아 병합 없이 변환했습니다 (" + block.id() + ")");
		}

		StringBuilder sb = new StringBuilder();
		sb.append("<div").append(Html.styleAttr(StyleTheme.TABLE_WRAPPER)).append(">\n");
		sb.append("<table").append(Html.styleAttr(StyleTheme.TABLE)).append(">\n");
		List<Block> rows = block.children();
		for (int r = 0; r < rows.size(); r++) {
			Block row = rows.get(r);
			if (!"table_row".equals(row.type())) {
				ctx.warn("표 안의 알 수 없는 블록을 건너뛰었습니다: " + row.type() + " (" + row.id() + ")");
				continue;
			}
			sb.append("<tr>");
			int c = 0;
			for (JsonNode cell : row.data().path("cells")) {
				boolean header = (columnHeader && r == 0) || (rowHeader && c == 0);
				String tag = header ? "th" : "td";
				List<RichText> text = RichText.listFrom(cell);
				sb.append('<')
					.append(tag)
					.append(Html.styleAttr(header ? StyleTheme.TABLE_HEADER_CELL : StyleTheme.TABLE_CELL))
					.append('>')
					.append(RichTextRenderer.render(text))
					.append("</")
					.append(tag)
					.append('>');
				c++;
			}
			sb.append("</tr>\n");
		}
		return sb.append("</table>\n</div>").toString();
	}

}
