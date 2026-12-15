package dev.notioncli.convert.highlight;

import dev.notioncli.convert.style.StyleTheme;

/** 색을 입히는 토큰 종류. 색상 값은 {@link StyleTheme}에 있다. */
enum TokenType {

	KEYWORD(StyleTheme.SYNTAX_KEYWORD), STRING(StyleTheme.SYNTAX_STRING), COMMENT(StyleTheme.SYNTAX_COMMENT),
	NUMBER(StyleTheme.SYNTAX_NUMBER), FUNCTION(StyleTheme.SYNTAX_FUNCTION), PROPERTY(StyleTheme.SYNTAX_NUMBER),
	VARIABLE(StyleTheme.SYNTAX_VARIABLE);

	final String style;

	TokenType(String style) {
		this.style = style;
	}

}
