package dev.notioncli.convert;

import java.util.List;

import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Annotations;
import dev.notioncli.notion.model.RichText;

/** rich text 배열을 인라인 HTML로 바꾼다. */
public final class RichTextRenderer {

	private RichTextRenderer() {
	}

	public static String render(List<RichText> texts) {
		StringBuilder sb = new StringBuilder();
		for (RichText t : texts) {
			sb.append(renderOne(t));
		}
		return sb.toString();
	}

	public static String plain(List<RichText> texts) {
		StringBuilder sb = new StringBuilder();
		for (RichText t : texts) {
			sb.append(t.plainText());
		}
		return sb.toString();
	}

	private static String renderOne(RichText t) {
		String html = Html.escape(t.plainText()).replace("\n", "<br>");
		Annotations a = t.annotations();
		// 안쪽부터 감싼다: code → 서식 → 색상 → 링크
		if (a.code()) {
			html = "<code" + Html.styleAttr(StyleTheme.INLINE_CODE) + ">" + html + "</code>";
		}
		if (a.bold()) {
			html = "<strong>" + html + "</strong>";
		}
		if (a.italic()) {
			html = "<em>" + html + "</em>";
		}
		if (a.strikethrough()) {
			html = "<s>" + html + "</s>";
		}
		if (a.underline()) {
			html = "<u>" + html + "</u>";
		}
		String color = StyleTheme.color(a.color());
		if (!color.isEmpty()) {
			html = "<span" + Html.styleAttr(color) + ">" + html + "</span>";
		}
		if (t.href() != null) {
			html = "<a href=\"" + Html.escape(t.href()) + "\">" + html + "</a>";
		}
		return html;
	}

}
