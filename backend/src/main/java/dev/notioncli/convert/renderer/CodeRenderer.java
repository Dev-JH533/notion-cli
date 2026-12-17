package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.highlight.HljsLanguage;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

/**
 * 코드 블록을 회색 상자 안의 {@code <pre><code>}로 바꾼다.
 *
 * <p>
 * 코드는 글자 서식 없이 텍스트로만 옮긴다. 줄바꿈과 공백은 {@code <pre>}가 그대로 보여 준다. 언어 이름은 상자 위쪽에 작게 표시하고,
 * "plain text"면 표시하지 않는다. 구문 색상은 직접 입히지 않는다. {@code <pre>}에 highlight.js 언어
 * 이름({@link HljsLanguage})을 class로 넣어 블로그의 highlight.js(Tistory 플러그인이나 스킨)가 맞는 언어로 칠하게
 * 한다(docs/decisions/0004).
 */
public final class CodeRenderer implements BlockRenderer {

	private static final String PLAIN_TEXT = "plain text";

	@Override
	public Set<String> types() {
		return Set.of("code");
	}

	@Override
	public String render(Block block, RenderContext ctx) {
		StringBuilder sb = new StringBuilder("<div").append(Html.styleAttr(StyleTheme.CODE_BLOCK)).append(">");
		String language = block.data().path("language").asString(PLAIN_TEXT);
		if (!language.isEmpty() && !language.equals(PLAIN_TEXT)) {
			sb.append("<div")
				.append(Html.styleAttr(StyleTheme.CODE_LANGUAGE))
				.append(">")
				.append(Html.escape(language))
				.append("</div>");
		}
		sb.append("<pre class=\"")
			.append(HljsLanguage.of(language))
			.append("\"")
			.append(Html.styleAttr(StyleTheme.CODE_PRE))
			.append("><code");
		String codeClass = HljsLanguage.codeClass(language);
		if (codeClass != null) {
			sb.append(" class=\"").append(codeClass).append("\"");
		}
		sb.append(Html.styleAttr(StyleTheme.CODE_TEXT))
			.append(">")
			.append(Html.escape(RichTextRenderer.plain(block.richText())))
			.append("</code></pre>");
		if (!block.caption().isEmpty()) {
			sb.append("<div")
				.append(Html.styleAttr(StyleTheme.CODE_CAPTION))
				.append(">")
				.append(RichTextRenderer.render(block.caption()))
				.append("</div>");
		}
		return sb.append("</div>").toString();
	}

}
