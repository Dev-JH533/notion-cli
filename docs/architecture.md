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
[frontend] 미리보기 / HTML 소스 / 복사
```

## 백엔드 패키지 (`dev.notioncli`)

| 패키지 | 역할 | 의존해도 되는 것 |
|---|---|---|
| `notion.model` | Block, RichText, Annotations | Jackson |
| `notion` | Notion REST 호출, 블록 트리 조회, URL 파싱 | `notion.model`, Spring |
| `convert` | 블록 → HTML 변환 (순수 Java) | `notion.model`만 |
| `convert.renderer` | 블록 유형별 `BlockRenderer` 구현 | `convert`, `notion.model` |
| `convert.style` | 인라인 스타일, 노션 색상표 | 없음 |
| `app` | 조회와 변환을 잇는 서비스 | `notion`, `convert` |
| `api` | REST 컨트롤러, 예외 → HTTP 응답 | `app`, `convert`(DTO) |

경계는 `ArchitectureTest`가 검사한다.

`convert`를 순수하게 두는 이유: 변환 규칙이 이 프로젝트에서 가장 많이 바뀌는 부분이다.
Notion API나 Spring 없이 JSON fixture만으로 빠르게 검증할 수 있어야 한다.

## Notion API

- 인증: Internal Integration 토큰 (`NOTION_TOKEN`). 페이지를 integration에 공유해야 읽을 수 있다.
- `Notion-Version` 헤더는 `application.properties`에 고정한다.
- 하위 블록은 블록마다 `GET /blocks/{id}/children`으로 따로 조회한다. 한 번에 최대 100개, `next_cursor`로 이어 읽는다.
- 요청 제한은 초당 약 3회. 429 응답이면 `Retry-After`만큼 기다렸다가 최대 3번 재시도한다.
- 동기화 블록 사본(`synced_block.synced_from`)은 원본 블록 ID로 하위 블록을 읽는다.
- 노션에 업로드한 파일 URL은 약 1시간 뒤 만료된다.

## 테스트 구성

| 종류 | 위치 | 확인하는 것 |
|---|---|---|
| golden | `convert/GoldenFileTest` + `resources/golden/*` | 블록 JSON → HTML/이미지/경고 출력 |
| 아키텍처 | `ArchitectureTest` | 패키지 의존 방향 |
| 단위 | `notion/PageIdParserTest` 등 | 개별 로직 |
| 컨텍스트 | `BackendApplicationTests` | Spring 설정이 뜨는지 |

## 아직 없는 것

- 이미지 zip 다운로드 (`GET /api/convert/{id}/images.zip`) — 변환 시점에 이미지를 임시 폴더로 받아 두는 방식 예정
- 실제 노션 페이지를 golden fixture로 저장하는 도구 (개인 정보 제거 포함)
- 목록 묶기(`ListGrouper`) 등 `block-mapping.md`의 미구현 블록
