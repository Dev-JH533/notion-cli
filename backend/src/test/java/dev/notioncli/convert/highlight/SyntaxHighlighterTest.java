package dev.notioncli.convert.highlight;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SyntaxHighlighterTest {

	private static final String KEYWORD = "<span style=\"color:#0077AA;\">";

	private static final String STRING = "<span style=\"color:#669900;\">";

	private static final String COMMENT = "<span style=\"color:#708090;\">";

	private static final String NUMBER = "<span style=\"color:#990055;\">";

	private static final String FUNCTION = "<span style=\"color:#DD4A68;\">";

	private static final String VARIABLE = "<span style=\"color:#EE9900;\">";

	@Test
	void 지원하지_않는_언어는_이스케이프만_한다() {
		assertThat(SyntaxHighlighter.highlight("if (a < b) \"x\"", "plain text"))
			.isEqualTo("if (a &lt; b) &quot;x&quot;");
		assertThat(SyntaxHighlighter.highlight("x", null)).isEqualTo("x");
	}

	@Test
	void 문자열_안의_키워드와_주석_기호는_칠하지_않는다() {
		assertThat(SyntaxHighlighter.highlight("\"if // x\"", "java")).isEqualTo(STRING + "&quot;if // x&quot;</span>");
	}

	@Test
	void 이스케이프된_따옴표에서_문자열이_끝나지_않는다() {
		assertThat(SyntaxHighlighter.highlight("'a\\'b' c", "javascript"))
			.isEqualTo(STRING + "&#39;a\\&#39;b&#39;</span> c");
	}

	@Test
	void 닫히지_않은_문자열은_줄_끝에서_멈춘다() {
		assertThat(SyntaxHighlighter.highlight("\"abc\nreturn", "java"))
			.isEqualTo(STRING + "&quot;abc</span>\n" + KEYWORD + "return</span>");
	}

	@Test
	void 이름_뒤에_괄호가_오면_함수다() {
		assertThat(SyntaxHighlighter.highlight("foo (1) foo", "python"))
			.isEqualTo(FUNCTION + "foo</span> (" + NUMBER + "1</span>) foo");
	}

	@Test
	void 단어_중간의_숫자와_키워드는_칠하지_않는다() {
		assertThat(SyntaxHighlighter.highlight("a1 ifx", "java")).isEqualTo("a1 ifx");
	}

	@Test
	void SQL_키워드는_대소문자를_구분하지_않는다() {
		assertThat(SyntaxHighlighter.highlight("Select x", "sql")).isEqualTo(KEYWORD + "Select</span> x");
	}

	@Test
	void JSON_속성_이름과_문자열_값을_구분한다() {
		assertThat(SyntaxHighlighter.highlight("{\"k\" : \"v\"}", "json"))
			.isEqualTo("{" + NUMBER + "&quot;k&quot;</span> : " + STRING + "&quot;v&quot;</span>}");
	}

	@Test
	void 셸의_샵은_단어_처음에서만_주석이다() {
		assertThat(SyntaxHighlighter.highlight("echo a#b $# # c", "bash"))
			.isEqualTo("echo a#b " + VARIABLE + "$#</span> " + COMMENT + "# c</span>");
	}

	@Test
	void 셸_옵션_이름_안의_키워드는_칠하지_않는다() {
		assertThat(SyntaxHighlighter.highlight("claude --plugin-in x ${HOME}", "shell"))
			.isEqualTo("claude --plugin-in x " + VARIABLE + "${HOME}</span>");
	}

	@Test
	void 셸의_작은따옴표는_역슬래시를_이스케이프로_보지_않는다() {
		assertThat(SyntaxHighlighter.highlight("'a\\' b", "bash")).isEqualTo(STRING + "&#39;a\\&#39;</span> b");
	}

	@Test
	void 블록_주석은_여러_줄에_걸친다() {
		assertThat(SyntaxHighlighter.highlight("/* a\nb */x", "java")).isEqualTo(COMMENT + "/* a\nb */</span>x");
	}

}
