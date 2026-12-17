# 0004. 코드 구문 색상은 Tistory 스킨의 highlight.js에 맡긴다

- 상태: 확정 (2026-12-17). 2026-12-15 결정(직접 만든 토큰 분리기 + 인라인 색)을 대체한다

변환기는 코드 블록에 색을 입히지 않는다. `<pre class="…">`에 노션 언어에 맞는 highlight.js 언어 이름을 넣고,
색은 Tistory 스킨의 highlight.js가 칠하게 한다.

- 이름 변환은 `convert.highlight.HljsLanguage`가 한다. 예: `html`→`xml`, `shell`→`bash`, `c++`→`cpp`, `plain text`→`plaintext`.
- 대응하는 이름이 없는 언어(mermaid 등)는 `plaintext`로 둔다. 엉뚱한 언어로 칠해지지 않게 하려는 것이다.
- 이 class는 decisions/0002(스타일은 인라인)의 예외다. 우리 스타일이 아니라 스킨 하이라이터에 언어를 알려 주는 값이다.
- 발행 글의 색은 스킨의 highlight.js 테마를 따른다. 노션 색과 같을 필요는 없다(사용자 결정, 2026-12-17).
- 앱 미리보기에서는 코드에 색이 없다.

## 이전 결정과 바꾼 이유

2026-12-15에는 Tistory 스킨에 하이라이터 CSS가 없다고 보고, 언어별 규칙으로 토큰을 나눠 `<span style="color:…">`를 넣었다
(`SyntaxHighlighter`, 지원 언어 Java, JavaScript/TypeScript, JSON, Python, SQL, Bash).

진행기 2편 발행 글의 페이지 소스와 개발자 도구로 확인한 결과는 달랐다.

- Tistory는 저장할 때 `<pre>` 안의 `<span style>`을 모두 지운다. `<pre>` 안 `<code>`의 `style`도 지운다.
- Tistory 스킨에는 highlight.js와 그 테마 CSS(`xcode.min.css`)가 있다. `<pre>`의 class를 언어로 읽어 `hljs-*` class로 칠한다.
- `<pre>`에 class가 없으면 Tistory가 저장할 때 언어를 자동 감지해 넣는데 자주 틀렸다.
  typescript 코드에 `reasonml`, 치환자 줄에 `coq`·`clean`이 붙었다.

인라인 색은 발행 글에 남지 않으므로 토큰 분리기를 지웠다.
