package dev.notioncli.convert;

/** HTML 문자열 작성 도우미. */
public final class Html {

	private Html() {
	}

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
		return sb.toString();
	}

	/** style이 비어 있으면 속성을 붙이지 않는다. */
	public static String styleAttr(String style) {
		return style == null || style.isEmpty() ? "" : " style=\"" + escape(style) + "\"";
	}

}
