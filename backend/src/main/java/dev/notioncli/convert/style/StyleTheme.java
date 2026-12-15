package dev.notioncli.convert.style;

import java.util.List;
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

	/** 자리표시 박스의 첫 줄: 번호, 파일 이름, 캡션. */
	public static final String IMAGE_PLACEHOLDER_LABEL = "margin:0;";

	/** 자리표시 박스의 업로드 안내 문구. */
	public static final String IMAGE_PLACEHOLDER_GUIDE = "margin:8px 0 0;font-size:0.85em;color:#787774;";

	public static final String QUOTE = "border-left:3px solid #37352F;padding:0.2em 0 0.2em 0.9em;margin:1em 0;";

	/** 중첩 단계별 글머리 기호 모양. 노션과 같이 3단계마다 처음으로 돌아간다. */
	private static final List<String> BULLET_TYPES = List.of("disc", "circle", "square");

	/** 중첩 단계별 번호 모양. */
	private static final List<String> NUMBER_TYPES = List.of("decimal", "lower-alpha", "lower-roman");

	/**
	 * ul/ol 태그 스타일. Tistory 스킨이 "ol, ul { list-style:none; margin:0; padding:0 }"으로 목록
	 * 기호를 지우는 경우가 있어(docs/tistory-compat.md) 모양과 들여쓰기를 인라인으로 넣는다.
	 * @param tag ul 또는 ol
	 * @param depth 목록 중첩 단계. 가장 바깥이 0
	 */
	public static String list(String tag, int depth) {
		List<String> types = "ol".equals(tag) ? NUMBER_TYPES : BULLET_TYPES;
		return "list-style-type:" + types.get(depth % types.size()) + ";padding-left:1.7em;margin:"
				+ (depth == 0 ? "0.5em 0" : "0") + ";";
	}

	/** 노션의 들여쓴 하위 블록(문단, 할 일 아래). */
	public static final String INDENT = "margin-left:1.5em;";

	/** 콜아웃 박스. 배경색은 블록 색에 따라 뒤에 붙인다. */
	public static final String CALLOUT = "border-radius:4px;padding:12px 16px;margin:1em 0;";

	/** 색이 default인 콜아웃의 배경. 노션 기본 콜아웃과 같은 회색이다. */
	public static final String CALLOUT_DEFAULT_BACKGROUND = "background:#F1F1EF;";

	/** 글자색만 지정된 콜아웃. 노션처럼 배경 없이 테두리를 그린다. */
	public static final String CALLOUT_BORDER = "border:1px solid #E9E9E7;";

	/** 콜아웃 아이콘(이모지)과 본문 사이 간격. */
	public static final String CALLOUT_ICON = "margin-right:8px;";

	/** 콜아웃 안 하위 블록. */
	public static final String CALLOUT_CHILDREN = "margin-top:8px;";

	/** 북마크·링크 미리보기 카드. */
	public static final String LINK_CARD = "border:1px solid #E9E9E7;border-radius:4px;padding:12px 16px;margin:1em 0;";

	/** 링크 카드의 URL 줄. 긴 URL이 박스를 넘지 않게 줄을 바꾼다. */
	public static final String LINK_CARD_URL = "word-break:break-all;";

	/** 링크 카드의 캡션. */
	public static final String LINK_CARD_CAPTION = "font-size:0.85em;color:#787774;margin-top:6px;";

	/**
	 * 할 일 체크 상자. ☑/☐ 문자는 글꼴에 따라 이모지로 그려져 크기가 달라지므로 px로 고정한 상자를 쓴다. 빈 span은 에디터가 지울 수 있어
	 * 안에 글자(&amp;nbsp; 또는 ✓)를 넣는다.
	 */
	public static final String TODO_BOX = "display:inline-block;box-sizing:border-box;width:16px;height:16px;border:1.5px solid #37352F;border-radius:3px;vertical-align:-2px;margin-right:6px;font-size:12px;line-height:13px;text-align:center;";

	/** 체크한 상자. 노션처럼 파란 배경에 흰 체크. */
	public static final String TODO_BOX_CHECKED = TODO_BOX + "background:#2383E2;border-color:#2383E2;color:#FFFFFF;";

	/** 체크한 할 일의 텍스트. 노션처럼 취소선과 회색. */
	public static final String TODO_CHECKED = "text-decoration:line-through;color:#787774;";

	/** 표가 화면보다 넓을 때 가로 스크롤이 생기도록 감싸는 div. */
	public static final String TABLE_WRAPPER = "overflow-x:auto;margin:1em 0;";

	public static final String TABLE = "border-collapse:collapse;width:100%;font-size:0.95em;";

	public static final String TABLE_CELL = "border:1px solid #E9E9E7;padding:6px 10px;vertical-align:top;text-align:left;";

	public static final String TABLE_HEADER_CELL = TABLE_CELL + "background:#F7F6F3;font-weight:600;";

	/** 코드 블록을 감싸는 회색 상자. */
	public static final String CODE_BLOCK = "background:#F7F6F3;border-radius:4px;padding:12px 16px;margin:1em 0;";

	public static final String CODE_LANGUAGE = "font-size:12px;color:#787774;margin-bottom:6px;";

	/** 스킨의 pre 스타일(배경, 테두리, 여백)이 상자와 겹치지 않도록 직접 지정한다. */
	public static final String CODE_PRE = "margin:0;padding:0;border:0;background:transparent;overflow-x:auto;white-space:pre;line-height:1.5;font-size:85%;color:#37352F;font-family:SFMono-Regular,Menlo,Consolas,monospace;";

	public static final String CODE_TEXT = "background:transparent;padding:0;color:inherit;font-size:inherit;font-family:inherit;";

	public static final String CODE_CAPTION = "font-size:12px;color:#787774;margin-top:8px;";

	/** 코드 구문 색상. 노션 코드 블록(Prism 기본 테마)과 같은 색이다. */
	public static final String SYNTAX_KEYWORD = "color:#0077AA;";

	public static final String SYNTAX_STRING = "color:#669900;";

	public static final String SYNTAX_COMMENT = "color:#708090;";

	/** 숫자, true/false/null, JSON 속성 이름. */
	public static final String SYNTAX_NUMBER = "color:#990055;";

	public static final String SYNTAX_FUNCTION = "color:#DD4A68;";

	/** 셸 변수($NAME). */
	public static final String SYNTAX_VARIABLE = "color:#EE9900;";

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
