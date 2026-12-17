package dev.notioncli.convert;

/** HTML 문자열 작성 도우미. */
public final class Html {

	private Html() {
	}

	/** Tistory 치환자(`[##_Image|…_##]` 등)의 시작 표시. */
	private static final String TISTORY_TOKEN_OPEN = "[##_";

	/**
	 * Tistory는 본문 어디에 있든 {@code [##_…_##]} 글자를 치환자로 바꾼다. 본문 글자에 이 문법이 있으면 {@code [} 뒤에 폭
	 * 없는 공백({@code &#8203;})을 넣어 치환자로 읽히지 않게 한다. 편집기가 엔티티를 글자로 풀어도 폭 없는 공백은 남는다.
	 */
	private static final String TISTORY_TOKEN_OPEN_BROKEN = "[&#8203;##_";

	public static String escape(String text) {
		if (text == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(text.length());
		for (char c : text.toCharArray()) {
			switch (c) {
				case '&' -> sb.append("&amp;");
				case '<' -> sb.append("&lt;");
				case '>' -> sb.append("&gt;");
				case '"' -> sb.append("&quot;");
				case '\'' -> sb.append("&#39;");
				default -> sb.append(c);
			}
		}
		return sb.toString().replace(TISTORY_TOKEN_OPEN, TISTORY_TOKEN_OPEN_BROKEN);
	}

	/** style이 비어 있으면 속성을 붙이지 않는다. */
	public static String styleAttr(String style) {
		return style == null || style.isEmpty() ? "" : " style=\"" + escape(style) + "\"";
	}

}
