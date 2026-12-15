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
		if (t.href() != null && !isNotionPageMention(t)) {
			html = "<a href=\"" + Html.escape(t.href()) + "\">" + html + "</a>";
		}
		return html;
	}

	/**
	 * 노션 페이지·데이터베이스 mention의 링크는 notion.so 주소다. 비공개 페이지면 블로그 독자가 열 수 없으므로 링크를 빼고 제목 글자만
	 * 남긴다.
	 */
	private static boolean isNotionPageMention(RichText t) {
		return "mention".equals(t.type()) && ("page".equals(t.mentionType()) || "database".equals(t.mentionType()));
	}

}
