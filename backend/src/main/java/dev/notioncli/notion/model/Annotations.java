package dev.notioncli.notion.model;

/**
 * Notion rich text의 서식 정보. color는 "default", "red", "blue_background" 같은 Notion 색상 이름이다.
 */
public record Annotations(boolean bold, boolean italic, boolean strikethrough, boolean underline, boolean code,
		String color) {

	public static final Annotations PLAIN = new Annotations(false, false, false, false, false, "default");

}
