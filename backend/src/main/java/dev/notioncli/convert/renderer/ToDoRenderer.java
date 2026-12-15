package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

/**
 * 할 일 블록을 체크 상자로 시작하는 문단으로 바꾼다. 상자는 인라인 스타일 span이다. {@code <input type="checkbox">}는
 * Tistory 에디터가 지울 수 있고, ☑/☐ 문자는 글꼴에 따라 이모지로 그려져 크기가 달라지므로 쓰지 않는다. 체크한 항목은 노션처럼 취소선과 회색으로
 * 표시한다.
 */
public final class ToDoRenderer implements BlockRenderer {

	@Override
	public Set<String> types() {
		return Set.of("to_do");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		boolean checked = block.data().path("checked").asBoolean(false);
		String style = StyleTheme.color(block.data().path("color").asString("default"));
		String text = RichTextRenderer.render(block.richText());
		if (checked && !text.isEmpty()) {
			text = "<span" + Html.styleAttr(StyleTheme.TODO_CHECKED) + ">" + text + "</span>";
		}
		String box = checked ? "<span" + Html.styleAttr(StyleTheme.TODO_BOX_CHECKED) + ">✓</span>"
				: "<span" + Html.styleAttr(StyleTheme.TODO_BOX) + ">&nbsp;</span>";
		String html = "<p" + Html.styleAttr(style) + ">" + box + text + "</p>";
		if (!block.children().isEmpty()) {
			html += "\n<div" + Html.styleAttr(StyleTheme.INDENT) + ">\n" + ctx.renderChildren(block) + "</div>";
		}
		return html;
	}

}
