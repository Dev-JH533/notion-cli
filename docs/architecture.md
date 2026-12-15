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
  ← { pageId, title, html, images[], warnings[] }
[frontend] HTML 편집(CodeMirror) ↔ 미리보기 / 복사
```

## 백엔드 패키지 (`dev.notioncli`)

| 패키지 | 역할 | 의존해도 되는 것 |
|---|---|---|
| `notion.model` | Block, RichText, Annotations | Jackson |
| `notion` | Notion REST 호출, 블록 트리 조회, URL 파싱 | `notion.model`, Spring |
| `convert` | 블록 → HTML 변환 (순수 Java) | `notion.model`만 |
| `convert.renderer` | 블록 유형별 `BlockRenderer` 구현 | `convert`, `notion.model` |
| `convert.style` | 인라인 스타일, 노션 색상표 | 없음 |
| `convert.highlight` | 코드 블록 구문 색상 (decisions/0004) | `convert`(Html), `convert.style` |
| `app` | 조회와 변환을 잇는 서비스 | `notion`, `convert` |
| `api` | REST 컨트롤러, 예외 → HTTP 응답 | `app`, `convert`(DTO) |
| `devtools` | 개발용 명령 (fixture 저장, 정리) | `notion`. 다른 패키지는 devtools를 참조하지 않는다 |

경계는 `ArchitectureTest`가 검사한다.

`convert`를 순수하게 두는 이유: 변환 규칙이 이 프로젝트에서 가장 많이 바뀌는 부분이다.
Notion API나 Spring 없이 JSON fixture만으로 빠르게 검증할 수 있어야 한다.

## 프런트엔드 (`frontend/app`)

| 위치 | 역할 |
|---|---|
| `app.vue` | 화면 전체: URL 입력, 경고, 편집기와 미리보기, 복사 |
| `components/HtmlEditor.vue` | CodeMirror 6 HTML 편집기 (v-model) |
| `composables/useHtmlDraft.ts` | 변환 결과(original)와 수정본(draft), 수정 여부, 되돌리기 |
| `composables/useDebounced.ts` | 입력이 멈춘 뒤 미리보기에 반영 (250ms) |
| `utils/htmlSourceMap.ts` | HTML 소스에서 태그별 위치를 찾고, 미리보기용 HTML에 `data-src` 번호를 넣음. 커서 위치 → 미리보기 요소 강조에 사용 |
| `types/convert.ts` | 백엔드 응답 타입 |

`data-src` 번호는 미리보기에만 들어가고 복사하는 HTML(draft)에는 들어가지 않는다.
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

- 이미지 zip 다운로드 (`GET /api/convert/{id}/images.zip`) — 변환 시점에 이미지를 임시 폴더로 받아 두는 방식 예정
- `block-mapping.md`의 미구현 블록
