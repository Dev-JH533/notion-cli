package dev.notioncli.convert.renderer;

import java.util.Set;

import dev.notioncli.convert.BlockRenderer;
import dev.notioncli.convert.Html;
import dev.notioncli.convert.RenderContext;
import dev.notioncli.convert.RichTextRenderer;
import dev.notioncli.convert.highlight.SyntaxHighlighter;
import dev.notioncli.convert.style.StyleTheme;
import dev.notioncli.notion.model.Block;

/**
 * 코드 블록을 회색 상자 안의 {@code <pre><code>}로 바꾼다.
 *
 * <p>
 * 코드는 글자 서식 없이 텍스트로만 옮긴다. 줄바꿈과 공백은 {@code <pre>}가 그대로 보여 준다. 언어 이름은 상자 위쪽에 작게 표시하고,
 * "plain text"면 표시하지 않는다. Java, JavaScript/TypeScript, JSON, Python, SQL, Bash는
 * {@link SyntaxHighlighter}로 색을 입힌다.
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
		sb.append("<pre")
			.append(Html.styleAttr(StyleTheme.CODE_PRE))
			.append("><code")
			.append(Html.styleAttr(StyleTheme.CODE_TEXT))
			.append(">")
			.append(SyntaxHighlighter.highlight(RichTextRenderer.plain(block.richText()), language))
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
