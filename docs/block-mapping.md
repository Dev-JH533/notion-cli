# 블록 매핑

상태: ✅ 구현 + golden 테스트 / 🚧 진행 중 / ⬜ 미구현 / ⛔ 범위 제외

> 이 표는 `DocsConsistencyTest`가 읽는다. 첫 열에는 Notion 블록 type 이름을 백틱으로 적고,
> 상태 열에는 위 기호 하나만 쓴다. ✅ 목록과 `HtmlConverter`에 등록된 type이 다르면 테스트가 실패한다.

| Notion type | HTML | 상태 | 비고 |
|---|---|---|---|
| `paragraph` | `<p>` | ✅ | 빈 문단은 `&nbsp;`. 하위 블록은 들여쓴 `<div>` |
| `heading_1`, `heading_2`, `heading_3` | `<h2>`~`<h4>` | ✅ | 글 제목이 h1 역할이라 한 단계 내림. 토글 제목은 `<details>` |
| `divider` | `<hr>` | ✅ | |
| `image` | 자리표시 박스 | ✅ | 번호, 파일명, 캡션, 업로드 안내 문구 표기. `.svg` 이름은 `.png`로. decisions/0003, 0005 |
| `bulleted_list_item` | `<ul><li>` | ✅ | 연속 항목을 하나의 `<ul>`로 묶음. 하위 블록은 `<li>` 안. 스킨이 목록 기호를 지우므로 `list-style-type`과 들여쓰기를 인라인으로 넣음. 중첩 단계별 모양 disc → circle → square |
| `numbered_list_item` | `<ol><li>` | ✅ | 다른 블록이 끼면 번호가 1부터 다시 시작 (노션과 같음). 중첩 단계별 번호 모양 1 → a → i (인라인 `list-style-type`) |
| `to_do` | 체크 상자 `<span>` + 텍스트 `<p>` | ✅ | input checkbox는 에디터가 지울 가능성이 있어 인라인 스타일 상자로 표시. ☑/☐ 문자는 글꼴에 따라 이모지로 그려져 크기가 달라서 쓰지 않음. 체크한 항목은 파란 상자 + ✓, 텍스트는 취소선 + 회색. 하위 블록은 들여쓴 `<div>` |
| `toggle` | `<details><summary>` | ✅ | 토글 제목과 같은 형식. 글자색은 `<summary>`에. 하위 블록은 `<details>` 안 |
| `quote` | `<blockquote>` | ✅ | 왼쪽 세로선 인라인 스타일. 하위 블록은 인용 안 |
| `callout` | 아이콘 + 배경색 `<div>` | ✅ | 아이콘은 이모지만 표시(파일·외부 아이콘은 생략). default 색은 회색 배경, 글자색이면 테두리 + 글자색. 하위 블록은 박스 안 |
| `code` | 회색 상자 `<div>` + `<pre><code>` | ✅ | 언어 이름을 위에 표시(plain text는 생략). 캡션은 아래. 구문 색상은 직접 입히지 않고 `<pre class>`에 highlight.js 언어 이름을 넣음(대응 없으면 `plaintext`). 색은 블로그의 highlight.js(Tistory 플러그인이나 스킨)가 칠함(decisions/0004). Mermaid는 `<code class="language-mermaid">`를 더해 스킨의 Mermaid 스크립트가 다이어그램으로 바꾸게 함. 코드 안 글자 서식은 무시 |
| `table` | `<table>` | ✅ | `table_row`는 표 안에서 함께 처리. 머리 행/열은 `<th>`. 가로 스크롤 div로 감쌈. 병합 셀은 경고 후 병합 없이 변환 |
| `column_list`, `column` | flex `<div>` | ⬜ | 모바일 줄바꿈 |
| `bookmark`, `link_preview` | 링크 카드 `<a>` | ✅ | 테두리 박스에 🔗 + URL 링크 + 캡션. 링크는 새 탭으로 열림(`target="_blank"`). API가 주는 URL과 캡션만 쓰고 사이트 제목은 가져오지 않음. URL이 없으면 경고 후 건너뜀 |
| `video`, `embed` | YouTube는 `<iframe>`, 나머지 링크 | ⬜ | |
| `equation` | `<code>` 텍스트 | ⬜ | 수식 렌더링 방식 미정 |
| `synced_block` | 원본 children 렌더링 | ✅ | 감싸는 태그 없이 하위 블록만 출력. 사본의 원본 조회는 `BlockTreeLoader`가 처리함. 내용이 비면 경고 |
| `child_page`, `child_database` | 출력 없음 | ⛔ | 다른 미구현 블록처럼 "지원하지 않는 블록" 경고를 남기고 건너뜀. 하위 페이지 제목도 넣지 않음 |

미구현 블록은 지금 `HtmlConverter`가 건너뛰고 경고를 남긴다.

renderer는 줄바꿈과 들여쓰기를 신경 쓰지 않고 HTML을 만든다. 변환 마지막에 `HtmlFormatter`가 블록 요소를 품은 요소를 여러 줄로 나누고 2칸씩 들여쓴다.
글자와 인라인 요소가 이어진 부분과 `<pre>` 안은 그대로 둔다. `HtmlFormatterTest`가 모든 golden 케이스에서 공백 말고 바뀐 것이 없는지 검사한다.

## rich text (블록이 아닌 인라인 서식)

| 요소 | HTML | 상태 |
|---|---|---|
| bold / italic / strikethrough / underline | `strong` / `em` / `s` / `u` | ✅ |
| code | 인라인 스타일 `<code>` | ✅ |
| color, 배경색 | `<span style>` (`StyleTheme`) | ✅ |
| 링크 | `<a href>` | ✅ |
| 줄바꿈 | `<br>` | ✅ |
| mention (페이지/날짜/사용자/링크) | 텍스트. 페이지·데이터베이스 mention은 notion.so 링크를 빼고 제목만. 링크 mention은 `<a href>` 유지 | ✅ |
| inline equation | `<code>` 텍스트 | ⬜ |
