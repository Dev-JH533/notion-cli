# notion-cli

노션 페이지를 Tistory 글쓰기 **HTML 모드**에 붙여넣을 HTML로 변환하는 개인용 도구.
Tistory 글쓰기 API는 2024-02 종료되어 자동 게시는 하지 않는다. 사용자가 결과를 복사해 붙여넣는다.

## 구조

```
backend/   Spring Boot 4, Java 21, Gradle   → Notion 조회 + HTML 변환 (포트 8080)
frontend/  Nuxt 4 (SPA)                     → URL 입력, 미리보기, 복사 (/api 는 8080으로 프록시)
docs/      설계 문서. 작업 전 관련 문서를 먼저 읽는다
scripts/   verify.sh 등 검증 스크립트
```

- 전체 구조와 패키지 경계: `docs/architecture.md`
- 블록별 변환 규칙과 진행 상태: `docs/block-mapping.md`
- 설계 결정 기록: `docs/decisions/`
- Tistory에서 살아남는 HTML 확인 결과: `docs/tistory-compat.md`

## 명령

| 목적 | 명령 |
|---|---|
| **전체 검증 (작업 완료 전 필수)** | `scripts/verify.sh` (빌드까지: `--full`) |
| 백엔드 테스트 | `cd backend && ./gradlew test` |
| golden 기대값 재생성 | `cd backend && ./gradlew test -Pgolden.update=true` |
| 백엔드 실행 | `cd backend && ./gradlew bootRun` (루트 `.env`의 `NOTION_TOKEN` 사용) |
| 프런트 실행 | `cd frontend && npm run dev` |

## 작업 규칙

1. **변환 규칙 변경은 golden 테스트부터.** `backend/src/test/resources/golden/<케이스>/input.json`을
   먼저 만들거나 고치고, 구현 후 `-Pgolden.update=true`로 기대값을 만든다. 생성된
   `expected.html`, `expected-meta.txt`의 diff를 직접 읽고 의도와 맞는지 확인한다.
   기대값을 검토 없이 갱신해 테스트를 통과시키지 않는다.
2. **새 블록 유형 추가 순서:** golden 케이스 추가 → `convert/renderer/`에 `BlockRenderer` 구현 →
   `HtmlConverter.withDefaultRenderers()`에 등록 → `docs/block-mapping.md` 상태 갱신.
3. **`convert` 패키지는 순수 Java.** Spring, Notion API 클라이언트, `api`/`app`을 참조하지 않는다.
   `ArchitectureTest`가 이 규칙을 검사한다. 규칙을 바꿔야 하면 테스트를 고치기 전에 사용자와 상의한다.
4. **변환 출력은 결정적이어야 한다.** 같은 입력이면 같은 HTML. 시간, 랜덤, 해시 순서에 의존하지 않는다.
5. **스타일은 인라인.** Tistory 스킨 CSS를 가정하지 않는다 (decisions/0002). 색상은 `StyleTheme`에만 둔다.
6. **이미지는 자리표시 박스 + 번호.** 본문에 `<img>`를 넣지 않는다 (decisions/0003).
7. **Tistory 호환성을 모르는 태그/속성**을 새로 쓰면 `docs/tistory-compat.md`에 "미확인"으로 추가한다.
8. **비밀값.** `.env`와 토큰은 커밋하지 않는다. 실제 노션 응답을 fixture로 저장할 때는
   만료 URL, 사용자 ID, 개인 내용을 지우거나 바꾼다.
9. 백엔드 API 응답 형식을 바꾸면 `frontend/app/types/convert.ts`도 같이 바꾼다.
10. 작업을 마치면 `scripts/verify.sh` 결과를 보고한다. 실패를 숨기거나 테스트를 건너뛰지 않는다.

## 코드 스타일

- Java: 탭 들여쓰기, DTO는 record, 주석과 사용자 메시지는 한국어.
- Vue: `<script setup lang="ts">`, TypeScript strict.
