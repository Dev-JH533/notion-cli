# 블록 매핑

상태: ✅ 구현 + golden 테스트 / 🚧 진행 중 / ⬜ 미구현 / ⛔ 범위 제외

| 노션 블록 | HTML | 상태 | 비고 |
|---|---|---|---|
| paragraph | `<p>` | ✅ | 빈 문단은 `&nbsp;`. 하위 블록은 들여쓴 `<div>` |
| heading_1~3 | `<h2>`~`<h4>` | ✅ | 글 제목이 h1 역할을 하므로 한 단계 내림 |
| 토글 heading | `<details><summary><hN>` | ✅ | Tistory 호환 미확인 |
| divider | `<hr>` | ✅ | |
| image | 자리표시 박스 | ✅ | 번호, 파일명, 캡션 표기. decisions/0003 |
| rich text 서식 | strong/em/s/u/code/span/a | ✅ | 색상은 `StyleTheme` |
| bulleted_list_item | `<ul><li>` | ⬜ | 연속 항목 묶기, 중첩 |
| numbered_list_item | `<ol><li>` | ⬜ | 연속 항목 묶기, 중첩 |
| to_do | `☑`/`☐` + 텍스트 | ⬜ | input checkbox는 에디터가 지울 가능성 |
| toggle | `<details><summary>` | ⬜ | |
| quote | `<blockquote>` | ⬜ | |
| callout | 아이콘 + 배경색 `<div>` | ⬜ | |
| code | `<pre><code>` | ⬜ | 언어 표시. 하이라이트는 후순위 |
| table / table_row | `<table>` | ⬜ | 헤더 행/열 옵션 |
| column_list / column | flex `<div>` | ⬜ | 모바일 줄바꿈 |
| bookmark / link_preview | 링크 카드 `<a>` | ⬜ | URL과 캡션만 |
| video / embed (YouTube) | YouTube는 `<iframe>`, 나머지 링크 | ⬜ | |
| equation | `<code>` 텍스트 | ⬜ | 수식 렌더링 방식 미정 |
| synced_block | 원본 children 렌더링 | ⬜ | 조회는 `BlockTreeLoader`가 처리함 |
| mention (rich text) | 텍스트 | ⬜ | 페이지/날짜/사용자 멘션 |
| child_page / child_database | 제목 텍스트 + 경고 | ⛔ | |

미구현 블록은 지금 `HtmlConverter`가 건너뛰고 경고를 남긴다.
