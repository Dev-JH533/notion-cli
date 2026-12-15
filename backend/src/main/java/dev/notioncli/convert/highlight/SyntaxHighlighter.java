package dev.notioncli.convert.highlight;

import dev.notioncli.convert.Html;

/**
 * 코드에 노션 라이트 테마와 같은 색을 {@code <span style>}로 입힌다.
 *
 * <p>
 * Tistory 스킨 CSS에 의존하지 않도록 class가 아닌 인라인 색을 쓴다(docs/decisions/0004). 언어마다 키워드, 주석, 문자열,
 * 숫자만 구분하는 단순한 규칙이라 문자열 보간이나 정규식 리터럴 같은 경우는 정확하지 않을 수 있다.
 */
public final class SyntaxHighlighter {

	private SyntaxHighlighter() {
	}

	/** 색을 입힌 HTML을 돌려준다. 지원하지 않는 언어면 이스케이프만 한다. */
	public static String highlight(String code, String notionLanguage) {
		LanguageSpec spec = LanguageSpec.forName(notionLanguage);
		if (spec == null) {
			return Html.escape(code);
		}
		return new Scanner(code, spec).run();
	}

	private static final class Scanner {

		private final String src;

		private final LanguageSpec spec;

		private final StringBuilder out = new StringBuilder();

		private int pos;

		private int plainStart;

		Scanner(String src, LanguageSpec spec) {
			this.src = src;
			this.spec = spec;
		}

		String run() {
			while (pos < src.length()) {
				int start = pos;
				TokenType type = next();
				if (type == null) {
					if (pos == start) {
						pos++;
					}
					continue;
				}
				out.append(Html.escape(src.substring(plainStart, start)));
				out.append("<span style=\"")
					.append(type.style)
					.append("\">")
					.append(Html.escape(src.substring(start, pos)))
					.append("</span>");
				plainStart = pos;
			}
			out.append(Html.escape(src.substring(plainStart)));
			return out.toString();
		}

		/** pos에서 토큰 하나를 읽고 종류를 돌려준다. 색을 입히지 않는 글자면 null. */
		private TokenType next() {
			char c = src.charAt(pos);
			String[] block = spec.blockComment();
			if (block != null && src.startsWith(block[0], pos)) {
				int end = src.indexOf(block[1], pos + block[0].length());
				pos = end < 0 ? src.length() : end + block[1].length();
				return TokenType.COMMENT;
			}
			for (String prefix : spec.lineComments()) {
				if (src.startsWith(prefix, pos) && (!spec.shell() || pos == 0 || isSpace(src.charAt(pos - 1)))) {
					int end = src.indexOf('\n', pos);
					pos = end < 0 ? src.length() : end;
					return TokenType.COMMENT;
				}
			}
			if (spec.quotes().indexOf(c) >= 0) {
				readString(c);
				return spec.jsonKeys() && nextNonSpace() == ':' ? TokenType.PROPERTY : TokenType.STRING;
			}
			if (spec.shell() && c == '$') {
				return readVariable();
			}
			if (isDigit(c) && (pos == 0 || !isWordPart(src.charAt(pos - 1)))) {
				while (pos < src.length() && (isWordPart(src.charAt(pos)) || src.charAt(pos) == '.')) {
					pos++;
				}
				return TokenType.NUMBER;
			}
			if (isWordStart(c)) {
				return readWord();
			}
			return null;
		}

		private void readString(char quote) {
			String triple = String.valueOf(quote).repeat(3);
			if (spec.tripleQuotes() && src.startsWith(triple, pos)) {
				int end = src.indexOf(triple, pos + 3);
				pos = end < 0 ? src.length() : end + 3;
				return;
			}
			boolean escapes = !(spec.shell() && quote == '\'');
			boolean multiline = spec.shell() || quote == '`';
			pos++;
			while (pos < src.length()) {
				char c = src.charAt(pos);
				if (escapes && c == '\\' && pos + 1 < src.length()) {
					pos += 2;
					continue;
				}
				if (c == '\n' && !multiline) {
					return;
				}
				pos++;
				if (c == quote) {
					return;
				}
			}
		}

		private TokenType readVariable() {
			int start = pos;
			pos++;
			if (pos < src.length() && src.charAt(pos) == '{') {
				int end = src.indexOf('}', pos);
				pos = end < 0 ? src.length() : end + 1;
			}
			else if (pos < src.length() && "?#@*!$0123456789".indexOf(src.charAt(pos)) >= 0) {
				pos++;
			}
			else {
				while (pos < src.length() && (Character.isLetterOrDigit(src.charAt(pos)) || src.charAt(pos) == '_')) {
					pos++;
				}
			}
			return pos - start > 1 ? TokenType.VARIABLE : null;
		}

		private TokenType readWord() {
			int start = pos;
			while (pos < src.length() && isWordPart(src.charAt(pos))) {
				pos++;
			}
			String word = src.substring(start, pos);
			String key = spec.caseInsensitive() ? word.toLowerCase(java.util.Locale.ROOT) : word;
			if (spec.keywords().contains(key)) {
				return TokenType.KEYWORD;
			}
			if (spec.literals().contains(key)) {
				return TokenType.NUMBER;
			}
			if (spec.functions() && nextNonSpace() == '(') {
				return TokenType.FUNCTION;
			}
			return null;
		}

		private char nextNonSpace() {
			int i = pos;
			while (i < src.length() && (src.charAt(i) == ' ' || src.charAt(i) == '\t')) {
				i++;
			}
			return i < src.length() ? src.charAt(i) : '\0';
		}

		private boolean isWordStart(char c) {
			return Character.isLetter(c) || c == '_';
		}

		private boolean isWordPart(char c) {
			return Character.isLetterOrDigit(c) || c == '_' || (spec.shell() && (c == '-' || c == '.' || c == '/'));
		}

		private static boolean isDigit(char c) {
			return c >= '0' && c <= '9';
		}

		private static boolean isSpace(char c) {
			return c == ' ' || c == '\t' || c == '\n' || c == ';';
		}

	}

}
