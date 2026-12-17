package dev.notioncli.convert.highlight;

import java.util.Map;

/**
 * 노션 코드 언어 이름을 highlight.js 언어 이름으로 바꾼다.
 *
 * <p>
 * Tistory는 저장할 때 {@code <pre>} 안의 색상 span을 지우고, 블로그의 highlight.js(Tistory 플러그인이나 스킨)가
 * {@code <pre>}의 class를 언어로 읽어 다시 칠한다. class가 없으면 Tistory가 언어를 자동 감지해 붙이는데 자주
 * 틀린다(docs/decisions/0004). 그래서 변환할 때 맞는 언어 이름을 넣는다. 대응하는 이름이 없는 언어는 {@code plaintext}로
 * 두어 엉뚱한 언어로 칠해지지 않게 한다.
 */
public final class HljsLanguage {

	private static final String PLAINTEXT = "plaintext";

	private static final Map<String, String> BY_NOTION_NAME = Map.ofEntries(Map.entry("arduino", "arduino"),
			Map.entry("assembly", "x86asm"), Map.entry("bash", "bash"), Map.entry("basic", "basic"),
			Map.entry("c", "c"), Map.entry("c#", "csharp"), Map.entry("c++", "cpp"), Map.entry("clojure", "clojure"),
			Map.entry("coffeescript", "coffeescript"), Map.entry("css", "css"), Map.entry("dart", "dart"),
			Map.entry("diff", "diff"), Map.entry("docker", "dockerfile"), Map.entry("elixir", "elixir"),
			Map.entry("erlang", "erlang"), Map.entry("f#", "fsharp"), Map.entry("go", "go"),
			Map.entry("graphql", "graphql"), Map.entry("groovy", "groovy"), Map.entry("haskell", "haskell"),
			Map.entry("html", "xml"), Map.entry("java", "java"), Map.entry("javascript", "javascript"),
			Map.entry("json", "json"), Map.entry("julia", "julia"), Map.entry("kotlin", "kotlin"),
			Map.entry("latex", "latex"), Map.entry("less", "less"), Map.entry("lisp", "lisp"), Map.entry("lua", "lua"),
			Map.entry("makefile", "makefile"), Map.entry("markdown", "markdown"), Map.entry("markup", "xml"),
			Map.entry("matlab", "matlab"), Map.entry("objective-c", "objectivec"), Map.entry("ocaml", "ocaml"),
			Map.entry("perl", "perl"), Map.entry("php", "php"), Map.entry("plain text", PLAINTEXT),
			Map.entry("powershell", "powershell"), Map.entry("protobuf", "protobuf"), Map.entry("python", "python"),
			Map.entry("r", "r"), Map.entry("ruby", "ruby"), Map.entry("rust", "rust"), Map.entry("scala", "scala"),
			Map.entry("scss", "scss"), Map.entry("shell", "bash"), Map.entry("sql", "sql"), Map.entry("swift", "swift"),
			Map.entry("typescript", "typescript"), Map.entry("vb.net", "vbnet"), Map.entry("xml", "xml"),
			Map.entry("yaml", "yaml"));

	private HljsLanguage() {
	}

	/**
	 * {@code <code>}에 넣을 class. Mermaid만 {@code language-mermaid}이고 나머지는 null이다.
	 *
	 * <p>
	 * 블로그에 Mermaid 스크립트를 넣으면 이 class로 코드 블록을 찾아 다이어그램으로 바꾼다(README). highlight.js는 모르는
	 * 언어의 {@code language-*} class를 만나면 그 블록을 칠하지 않고 건너뛴다. {@code <pre>} class는
	 * {@link #of}대로 {@code plaintext}라서 Tistory가 이 class를 지워도 엉뚱한 언어로 칠해지지 않는다.
	 */
	public static String codeClass(String notionLanguage) {
		return "mermaid".equals(notionLanguage) ? "language-mermaid" : null;
	}

	/** highlight.js 언어 이름. 대응하는 이름이 없으면 {@code plaintext}. */
	public static String of(String notionLanguage) {
		return notionLanguage == null ? PLAINTEXT : BY_NOTION_NAME.getOrDefault(notionLanguage, PLAINTEXT);
	}

}
