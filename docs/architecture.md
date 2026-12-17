# 아키텍처

## 흐름

```
[frontend] 노션 URL 입력 → POST /api/convert
[backend]
  api.ConvertController
    → app.ConvertService
        → notion.PageIdParser      URL → 페이지 ID
        → notion.BlockTreeLoader   블록 트리 재귀 조회 (NotionClient 사용)
        → convert.HtmlConverter    블록 트리 → HTML + 이미지 목록 + 경고
          → convert.HtmlFormatter  블록마다 줄을 나누고 들여쓰기 (화면 모양은 그대로)
  ← { pageId, title, html, images[], warnings[] }
[frontend] HTML 편집(CodeMirror) ↔ 미리보기 / 복사

[frontend] 이미지 zip 받기 → GET /api/pages/{pageId}/images.zip
[backend]
  api.ConvertController
    → app.ImageZipService
        → app.ConvertService.images   페이지를 다시 조회·변환해 새 이미지 URL을 얻음
        → image.ImageDownloader       이미지마다 다운로드 (Notion 토큰을 보내지 않음)
        → image.ImageZipWriter        zip 작성, 실패한 이미지는 누락된_이미지.txt
  ← application/zip, X-Missing-Images: 누락 수
```

zip을 요청할 때마다 다시 조회하는 이유는 `decisions/0005`에 있다.

## 백엔드 패키지 (`dev.notioncli`)

| 패키지 | 역할 | 의존해도 되는 것 |
|---|---|---|
| `notion.model` | Block, RichText, Annotations | Jackson |
| `notion` | Notion REST 호출, 블록 트리 조회, URL 파싱 | `notion.model`, Spring |
| `convert` | 블록 → HTML 변환 (순수 Java) | `notion.model`만 |
| `convert.renderer` | 블록 유형별 `BlockRenderer` 구현 | `convert`, `notion.model` |
| `convert.style` | 인라인 스타일, 노션 색상표 | 없음 |
| `convert.highlight` | 코드 블록 `<pre>`에 넣을 highlight.js 언어 이름 (decisions/0004) | 없음 |
| `image` | 이미지 URL 다운로드, SVG → PNG 변환, zip 작성 (decisions/0005) | Spring, JSVG. 다른 프로젝트 패키지는 참조하지 않는다 |
| `app` | 조회, 변환, 이미지 zip을 잇는 서비스 | `notion`, `convert`, `image` |
| `api` | REST 컨트롤러, 예외 → HTTP 응답 | `app`, `convert`(DTO). `notion`, `image`는 HTTP 응답으로 바꿀 예외 클래스만 참조한다 |
| `devtools` | 개발용 명령 (fixture 저장, 정리) | `notion`. 다른 패키지는 devtools를 참조하지 않는다 |

경계는 `ArchitectureTest`가 검사한다. 계층별 책임, 예외 처리, 이름 같은 작성 관례는 `backend-conventions.md`에 있다.

`convert`를 순수하게 두는 이유: 변환 규칙이 이 프로젝트에서 가장 많이 바뀌는 부분이다.
Notion API나 Spring 없이 JSON fixture만으로 빠르게 검증할 수 있어야 한다.

## 프런트엔드 (`frontend/app`)

| 위치 | 역할 |
|---|---|
| `app.vue` | 화면 전체 배치. 변환 결과와 편집 중인 HTML(draft)을 가지고 아래 컴포넌트에 나눠 준다. 새 변환·되돌리기 확인 창, 창 닫기 경고(`useLeaveGuard`) |
| `components/AppTopbar.vue` | 상단 바: 로고, 노션 URL 입력, 변환 버튼 |
| `components/EmptyGuide.vue` | 변환 전 첫 화면: 사용 순서, 노션 링크 복사 방법 |
| `components/DocBar.vue` | 결과 상단: 제목, 수정·경고 배지, 되돌리기, 복사 |
| `components/EditorWorkspace.vue` | 편집기와 미리보기, 너비 조절 막대, 커서 위치 → 미리보기 요소 강조, 미리보기 클릭 → 편집기 커서 이동. 판단은 `usePreviewSync`, 컴포넌트는 DOM 찾기와 스크롤만 |
| `components/HtmlEditor.vue` | CodeMirror 6 HTML 편집기 (v-model). 커서 위치를 알리고(`selection`), `revealAt(pos)`로 커서를 옮김 |
| `components/ImagePanel.vue` | 이미지 목록, zip 받기, Tistory 이미지 넣기. 자기 상태(`useImageZip`, `useImageInsert`)를 가진다 |
| `assets/css/main.css` | 공통 스타일: 색·모서리·그림자 변수(`:root`), 기본 글꼴, `.card`, `.btn`, `.badge`, `.banner`, `.input`, `.spinner`, `kbd`. `nuxt.config.ts`의 `css`로 전역 등록 |
| `composables/useConvert.ts` | 변환 요청 상태(요청 중, 오류, 결과) |
| `composables/useHtmlDraft.ts` | 변환 결과(original)와 수정본(draft), 수정 여부, 되돌리기 |
| `composables/useDebounced.ts` | 입력이 멈춘 뒤 미리보기에 반영 (250ms) |
| `composables/useClipboardCopy.ts` | 클립보드 복사, 복사됨 표시, 실패 안내 |
| `composables/useSplitPane.ts` | 편집기와 미리보기 너비 비율, 끌기·키보드 조절, 비율 기억 |
| `composables/usePreviewSync.ts` | 편집기 커서 → 강조할 미리보기 요소, 미리보기 클릭 → 옮길 커서 위치. 입력 중이거나 글자를 드래그한 경우는 무시 |
| `composables/useLeaveGuard.ts` | 수정한 상태에서 탭을 닫거나 새로고침하면 브라우저 확인 창(`beforeunload`) |
| `composables/useImageZip.ts` | 이미지 zip 다운로드 상태(받는 중, 오류, 누락 안내) |
| `composables/useImageInsert.ts` | 변환 직후 이미지 원본 크기 읽기, Tistory HTML 입력과 이미지 넣기 결과 안내 |
| `utils/request.ts` | 모든 백엔드 호출의 공통 함수. 연결 실패와 ProblemDetail 오류를 사용자용 메시지로 바꿈 |
| `utils/convert.ts` | 변환 요청(POST /api/convert) |
| `utils/imageZip.ts` | zip 경로와 파일 이름 만들기, zip 요청, 브라우저 저장 |
| `utils/imageInsert.ts` | Tistory 이미지 치환자 꺼내기, 크기 계산, 번호가 같은 박스 자리에 넣기 (decisions/0006) |
| `utils/htmlSourceMap.ts` | HTML 소스에서 태그별 위치를 찾고, 미리보기용 HTML에 `data-src` 번호를 넣음. 커서 위치 → 미리보기 요소 강조와, 미리보기 클릭 → 소스 위치(`sourceStartOf`)에 사용 |
| `utils/previewScroll.ts` | 강조한 요소가 미리보기 밖에 있을 때 스크롤할 위치 계산 |
| `utils/splitRatio.ts` | 너비 비율 제한, 마우스 위치 → 비율, 저장값 읽기 |
| `types/convert.ts` | 백엔드 응답 타입과 오류 타입(`ProblemDetail`) |

작성 관례(컴포넌트와 composable의 경계, 백엔드 호출 방식, import, 스타일)는 `frontend-conventions.md`에 있다.

`data-src` 번호는 미리보기에만 들어가고 복사하는 HTML(draft)에는 들어가지 않는다.
화면은 한 화면 높이(100vh) 안에 상단 바, 편집기와 미리보기, 이미지 목록이 모두 보이도록 세로 flex로 배치한다. 이미지 목록은 두 줄까지만 보이고 나머지는 목록 안에서 스크롤한다. 폭 900px 이하에서는 세로 한 줄 배치로 바뀌고 페이지가 스크롤된다.

수정본은 저장하지 않는다(사용자 결정, 2026-12-15). 수정한 상태에서 새로 변환하거나 창을 닫으면 확인 창을 띄운다.

## Notion API

- 인증: Internal Integration 토큰 (`NOTION_TOKEN`). 페이지를 integration에 공유해야 읽을 수 있다.
- `Notion-Version` 헤더는 `application.properties`에 고정한다.
- `BlockTreeLoader.loadRaw`는 응답 JSON에 하위 블록을 "children"으로 끼워 넣은 원본 트리를 만든다. 실제 변환과 golden fixture가 같은 형식을 쓴다.
- 하위 블록은 블록마다 `GET /blocks/{id}/children`으로 따로 조회한다. 한 번에 최대 100개, `next_cursor`로 이어 읽는다.
- 요청 제한은 초당 약 3회. 429 응답이면 `Retry-After`만큼 기다렸다가 최대 3번 재시도한다.
- 동기화 블록 사본(`synced_block.synced_from`)은 원본 블록 ID로 하위 블록을 읽는다.
- 노션에 업로드한 파일 URL은 약 1시간 뒤 만료된다.

## 테스트 구성

테스트 종류와 검증 장치 전체는 `docs/harness.md`에 정리했다.

## 아직 없는 것

- `block-mapping.md`의 미구현 블록
