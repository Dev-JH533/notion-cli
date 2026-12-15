# 블록 매핑

상태: ✅ 구현 + golden 테스트 / 🚧 진행 중 / ⬜ 미구현 / ⛔ 범위 제외

> 이 표는 `DocsConsistencyTest`가 읽는다. 첫 열에는 Notion 블록 type 이름을 백틱으로 적고,
> 상태 열에는 위 기호 하나만 쓴다. ✅ 목록과 `HtmlConverter`에 등록된 type이 다르면 테스트가 실패한다.

| Notion type | HTML | 상태 | 비고 |
|---|---|---|---|
| `paragraph` | `<p>` | ✅ | 빈 문단은 `&nbsp;`. 하위 블록은 들여쓴 `<div>` |
| `heading_1`, `heading_2`, `heading_3` | `<h2>`~`<h4>` | ✅ | 글 제목이 h1 역할이라 한 단계 내림. 토글 제목은 `<details>` |
| `divider` | `<hr>` | ✅ | |
| `image` | 자리표시 박스 | ✅ | 번호, 파일명, 캡션 표기. decisions/0003 |
| `bulleted_list_item` | `<ul><li>` | ⬜ | 연속 항목 묶기, 중첩 |
| `numbered_list_item` | `<ol><li>` | ⬜ | 연속 항목 묶기, 중첩 |
| `to_do` | `☑`/`☐` + 텍스트 | ⬜ | input checkbox는 에디터가 지울 가능성 |
| `toggle` | `<details><summary>` | ⬜ | |
| `quote` | `<blockquote>` | ⬜ | |
| `callout` | 아이콘 + 배경색 `<div>` | ⬜ | |
| `code` | `<pre><code>` | ⬜ | 언어 표시. 하이라이트는 후순위 |
| `table`, `table_row` | `<table>` | ⬜ | 헤더 행/열 옵션 |
| `column_list`, `column` | flex `<div>` | ⬜ | 모바일 줄바꿈 |
| `bookmark`, `link_preview` | 링크 카드 `<a>` | ⬜ | URL과 캡션만 |
| `video`, `embed` | YouTube는 `<iframe>`, 나머지 링크 | ⬜ | |
| `equation` | `<code>` 텍스트 | ⬜ | 수식 렌더링 방식 미정 |
| `synced_block` | 원본 children 렌더링 | ⬜ | 조회는 `BlockTreeLoader`가 처리함 |
| `child_page`, `child_database` | 제목 텍스트 + 경고 | ⛔ | |

미구현 블록은 지금 `HtmlConverter`가 건너뛰고 경고를 남긴다.

## rich text (블록이 아닌 인라인 서식)

| 요소 | HTML | 상태 |
|---|---|---|
| bold / italic / strikethrough / underline | `strong` / `em` / `s` / `u` | ✅ |
| code | 인라인 스타일 `<code>` | ✅ |
| color, 배경색 | `<span style>` (`StyleTheme`) | ✅ |
| 링크 | `<a href>` | ✅ |
| 줄바꿈 | `<br>` | ✅ |
| mention (페이지/날짜/사용자) | 텍스트 | ⬜ |
| inline equation | `<code>` 텍스트 | ⬜ |
