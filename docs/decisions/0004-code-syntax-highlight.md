# 0004. 코드 구문 색상은 블로그의 highlight.js에 맡긴다

- 상태: 확정 (2026-12-17). 2026-12-15 결정(직접 만든 토큰 분리기 + 인라인 색)을 대체한다

변환기는 코드 블록에 색을 입히지 않는다. `<pre class="…">`에 노션 언어에 맞는 highlight.js 언어 이름을 넣고,
색은 블로그에 있는 highlight.js가 칠하게 한다.
highlight.js는 Tistory 플러그인이나 스킨에 들어 있을 수 있다. 둘 다 없으면 코드는 색 없이 보인다.

- 이름 변환은 `convert.highlight.HljsLanguage`가 한다. 예: `html`→`xml`, `shell`→`bash`, `c++`→`cpp`, `plain text`→`plaintext`.
- 대응하는 이름이 없는 언어(mermaid 등)는 `plaintext`로 둔다. 엉뚱한 언어로 칠해지지 않게 하려는 것이다.
- Mermaid는 `<code class="language-mermaid">`도 넣는다. 스킨에 넣은 mermaid.js 스크립트(README 사용법 4)가 이 class로 블록을 찾아 다이어그램으로 바꾼다. 스킨에 스크립트가 없으면 코드 글자로 보인다.
  highlight.js(10·11)는 모르는 언어의 `language-*` class를 보면 그 블록을 칠하지 않고 건너뛴다. `<pre class="mermaid">`로 넣지 않는 이유는 highlight.js가 모르는 class를 무시하고 자동 감지로 칠하기 때문이다.
- 이 class는 decisions/0002(스타일은 인라인)의 예외다. 우리 스타일이 아니라 블로그의 highlight.js에 언어를 알려 주는 값이다.
- 발행 글의 색은 블로그 highlight.js의 테마를 따른다. 노션 색과 같을 필요는 없다(사용자 결정, 2026-12-17).
- 앱 미리보기에서는 코드에 색이 없다.

## 이전 결정과 바꾼 이유

2026-12-15에는 Tistory 스킨에 하이라이터 CSS가 없다고 보고, 언어별 규칙으로 토큰을 나눠 `<span style="color:…">`를 넣었다
(`SyntaxHighlighter`, 지원 언어 Java, JavaScript/TypeScript, JSON, Python, SQL, Bash).

진행기 2편 발행 글의 페이지 소스와 개발자 도구로 확인한 결과는 달랐다.

- Tistory는 저장할 때 `<pre>` 안의 `<span style>`을 모두 지운다. `<pre>` 안 `<code>`의 `style`도 지운다.
- 발행 글에 highlight.js 10.7.3과 테마 CSS(`xcode.min.css`)가 들어 있었다. 페이지 소스의 `<!-- SyntaxHighlight -->` 주석 안이라 Tistory 플러그인으로 보이고, 사용 중인 스킨(hELLO)에도 별도 highlight.js 설정이 있다. `<pre>`의 class를 언어로 읽어 `hljs-*` class로 칠한다.
- `<pre>`에 class가 없으면 Tistory가 저장할 때 언어를 자동 감지해 넣는데 자주 틀렸다.
  typescript 코드에 `reasonml`, 치환자 줄에 `coq`·`clean`이 붙었다.

인라인 색은 발행 글에 남지 않으므로 토큰 분리기를 지웠다.
