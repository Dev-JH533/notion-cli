package dev.notioncli.convert.highlight;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 언어 하나의 토큰 규칙.
 *
 * @param keywords 키워드. caseInsensitive면 소문자로 적는다
 * @param literals 숫자 색으로 칠할 값(true, null 등)
 * @param caseInsensitive 키워드 대소문자를 구분하지 않는다(SQL)
 * @param lineComments 줄 주석 시작 문자열
 * @param blockComment 블록 주석 시작과 끝. 없으면 null
 * @param quotes 문자열을 여는 따옴표 문자
 * @param tripleQuotes 따옴표 세 개짜리 문자열(파이썬, 자바 텍스트 블록)
 * @param functions 이름 바로 뒤에 {@code (}가 오면 함수 색으로 칠한다
 * @param shell 셸 규칙: {@code #}는 단어 처음에서만 주석, {@code $변수}, 단어에 {@code -./} 포함
 * @param jsonKeys 문자열 뒤에 {@code :}가 오면 속성 이름으로 칠한다
 */
record LanguageSpec(Set<String> keywords, Set<String> literals, boolean caseInsensitive, List<String> lineComments,
		String[] blockComment, String quotes, boolean tripleQuotes, boolean functions, boolean shell,
		boolean jsonKeys) {

	private static final String[] C_BLOCK = { "/*", "*/" };

	private static final LanguageSpec JAVA = new LanguageSpec(words("""
			abstract assert boolean break byte case catch char class const continue default do double else enum
			extends final finally float for goto if implements import instanceof int interface long native new
			package private protected public return short static strictfp super switch synchronized this throw
			throws transient try void volatile while var record yield sealed permits non-sealed"""),
			words("true false null"), false, List.of("//"), C_BLOCK, "\"'", true, true, false, false);

	private static final LanguageSpec JAVASCRIPT = new LanguageSpec(words("""
			break case catch class const continue debugger default delete do else export extends finally for
			function if import in instanceof let new return super switch this throw try typeof var void while
			with yield async await of static get set from as interface type enum implements private public
			protected readonly declare namespace abstract keyof"""), words("true false null undefined NaN Infinity"),
			false, List.of("//"), C_BLOCK, "\"'`", false, true, false, false);

	private static final LanguageSpec PYTHON = new LanguageSpec(words("""
			and as assert async await break class continue def del elif else except finally for from global if
			import in is lambda nonlocal not or pass raise return try while with yield match case"""),
			words("True False None"), false, List.of("#"), null, "\"'", true, true, false, false);

	private static final LanguageSpec SQL = new LanguageSpec(words("""
			select from where and or not insert into values update set delete create table drop alter add
			primary key foreign references join inner left right outer full cross on as group by order having
			limit offset distinct union all exists in is like between case when then else end index view
			default unique check constraint asc desc begin commit rollback with returning if replace"""),
			words("true false null"), true, List.of("--"), C_BLOCK, "'\"", false, true, false, false);

	private static final LanguageSpec BASH = new LanguageSpec(words("""
			if then else elif fi for while until do done case esac in function return export local readonly
			declare select time"""), Set.of(), false, List.of("#"), null, "\"'", false, false, true, false);

	private static final LanguageSpec JSON = new LanguageSpec(Set.of(), words("true false null"), false, List.of(),
			null, "\"", false, false, false, true);

	private static final Map<String, LanguageSpec> BY_NAME = Map.of("java", JAVA, "javascript", JAVASCRIPT,
			"typescript", JAVASCRIPT, "python", PYTHON, "sql", SQL, "bash", BASH, "shell", BASH, "json", JSON);

	/** 노션 언어 이름으로 규칙을 찾는다. 지원하지 않는 언어면 null이다. */
	static LanguageSpec forName(String notionLanguage) {
		return notionLanguage == null ? null : BY_NAME.get(notionLanguage);
	}

	private static Set<String> words(String text) {
		return Set.of(text.trim().split("\\s+"));
	}

}
