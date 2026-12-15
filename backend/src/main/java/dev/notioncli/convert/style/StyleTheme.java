package dev.notioncli.convert.style;

import java.util.Map;

/**
 * 변환 HTML에 넣는 인라인 스타일 모음.
 *
 * <p>
 * Tistory 스킨 CSS에 의존하지 않도록 스타일을 인라인으로 넣는다(docs/decisions/0002). 색상 값은 노션 라이트 테마 기준이다.
 */
public final class StyleTheme {

	private StyleTheme() {
	}

	private static final Map<String, String> TEXT_COLORS = Map.of("gray", "#787774", "brown", "#9F6B53", "orange",
			"#D9730D", "yellow", "#CB912F", "green", "#448361", "blue", "#337EA9", "purple", "#9065B0", "pink",
			"#C14C8A", "red", "#D44C47");

	private static final Map<String, String> BACKGROUND_COLORS = Map.of("gray", "#F1F1EF", "brown", "#F4EEEE", "orange",
			"#FBECDD", "yellow", "#FBF3DB", "green", "#EDF3EC", "blue", "#E7F3F8", "purple", "#F6F3F9", "pink",
			"#FAF1F5", "red", "#FDEBEC");

	public static final String INLINE_CODE = "background:rgba(135,131,120,0.15);color:#EB5757;border-radius:4px;padding:0.2em 0.4em;font-size:85%;";

	public static final String IMAGE_PLACEHOLDER = "border:2px dashed #E03E3E;padding:12px;text-align:center;color:#E03E3E;margin:1em 0;";

	/** 노션 색상 이름("red", "blue_background", "default")을 CSS 선언으로 바꾼다. default면 빈 문자열이다. */
	public static String color(String notionColor) {
		if (notionColor == null || notionColor.equals("default")) {
			return "";
		}
		if (notionColor.endsWith("_background")) {
			String bg = BACKGROUND_COLORS.get(notionColor.substring(0, notionColor.length() - "_background".length()));
			return bg == null ? "" : "background:" + bg + ";";
		}
		String fg = TEXT_COLORS.get(notionColor);
		return fg == null ? "" : "color:" + fg + ";";
	}

}
