# notion-cli

노션 페이지를 Tistory 글쓰기 **HTML 모드**에 붙여넣을 HTML로 변환하는 개인용 도구.
Tistory 글쓰기 API는 2024-02 종료되어 자동 게시는 하지 않는다. 사용자가 결과를 복사해 붙여넣는다.

## 구조

```
backend/   Spring Boot 4, Java 21, Gradle   → Notion 조회 + HTML 변환 (포트 8080)
frontend/  Nuxt 4 (SPA)                     → URL 입력, 미리보기, 복사 (/api 는 8080으로 프록시)
docs/      설계 문서. 작업 전 관련 문서를 먼저 읽는다
scripts/   verify.sh(전체 검증), run.ps1(루트 run.bat이 부르는 Windows 실행기)
.claude/   hook과 권한 설정. 동작 설명은 docs/harness.md
```

- 패키지 구성과 의존 방향: `docs/architecture.md`
- 백엔드 작성 관례(코드 위치, 예외, 주입, 추상화, 이름, 테스트 방식): `docs/backend-conventions.md`
- 프런트 작성 관례(컴포넌트·composable 경계, 백엔드 호출, import, 스타일): `docs/frontend-conventions.md`
- 블록별 변환 규칙과 진행 상태: `docs/block-mapping.md`
- 설계 결정 기록: `docs/decisions/`
- Tistory에서 유지되는 HTML 확인 결과: `docs/tistory-compat.md`
- 하네스(검증 장치) 설명: `docs/harness.md`
- 커밋 메시지 규칙(Conventional Commits): [`docs/commit-convention.md`](docs/commit-convention.md)

## 명령

| 목적 | 명령 |
|---|---|
| **전체 검증** | `scripts/verify.sh` (프런트 빌드까지: `--full`) |
| 백엔드 테스트 | `cd backend && ./gradlew test` |
| Java 포맷 맞추기 | `cd backend && ./gradlew format` |
| 프런트 린트 고치기 | `cd frontend && npm run lint:fix` |
| 프런트 테스트 | `cd frontend && npm test` |
| golden 기대값 재생성 | `cd backend && ./gradlew test -Pgolden.update=true` |
| 실제 페이지를 fixture로 저장 | `cd backend && ./gradlew captureFixture -Purl=<URL> -Pcase=<케이스> [-PmaskText=true] [-Pforce=true]` (`-Pforce`: 있는 케이스 덮어쓰기) |
| 백엔드 실행 | `cd backend && ./gradlew bootRun` |
| 프런트 실행 | `cd frontend && npm run dev` |

작업을 끝내면 Stop hook이 `scripts/verify.sh`를 자동 실행한다. 실패하면 종료가 막히고 실패 내용이 전달된다.
그 내용을 읽고 원인을 고친다. hook을 끄거나 우회하지 않는다.

## 작업 규칙

1. **변환 규칙 변경은 golden 테스트부터.** `backend/src/test/resources/golden/<케이스>/input.json`을
   먼저 만들거나 고치고, 구현 후 `-Pgolden.update=true`로 기대값을 만든다. 바뀐
   `expected.html`, `expected-meta.txt`의 diff를 읽고 의도한 변화만 있는지 확인한 뒤, 보고할 때 그 diff를 요약한다.
   기대값을 검토 없이 갱신해 테스트를 통과시키지 않는다.
2. **새 블록 유형 추가 순서:** golden 케이스 추가 → `convert/renderer/`에 `BlockRenderer` 구현 →
   `HtmlConverter.withDefaultRenderers()`에 등록 → `docs/block-mapping.md` 상태를 ✅로.
   `DocsConsistencyTest`가 문서의 ✅ 목록, 등록된 renderer, golden 케이스가 서로 맞는지 검사한다.
3. **`convert` 패키지는 순수 Java.** Spring, `NotionClient`, `api`/`app`/`devtools`를 참조하지 않는다.
   `ArchitectureTest`가 검사한다. 규칙 자체를 바꿔야 하면 테스트를 고치기 전에 사용자와 상의한다.
4. **변환 출력은 결정적이어야 한다.** 같은 입력이면 같은 HTML. 시간, 랜덤, 해시 순서에 의존하지 않는다.
5. **스타일은 인라인.** Tistory 스킨 CSS를 가정하지 않는다 (decisions/0002). 색상과 스타일 값은 `StyleTheme`에만 둔다.
6. **이미지는 자리표시 박스 + 번호.** 본문에 `<img>`를 넣지 않는다 (decisions/0003).
7. **Tistory 호환성을 모르는 태그나 속성**을 새로 쓰면 `docs/tistory-compat.md`에 "미확인"으로 추가한다.
8. **비밀값.** `.env` 파일과 `NOTION_TOKEN` 값은 읽거나 출력하지 않는다. hook과 권한 설정이 막는다.
   토큰이 필요한 명령(`bootRun`으로 실제 조회, `captureFixture`)은 사용자에게 실행을 요청한다.
9. **실제 페이지 fixture**는 `captureFixture`로만 만든다. 이 도구가 ID, 작성자, 시각, 만료 URL을 지운다.
   본문은 지우지 않으므로 저장된 `input.json`을 읽고 개인 정보가 보이면 사용자에게 알린다.
10. **프런트 로직은 `app/composables/`(상태)나 `app/utils/`(순수 함수)에 두고 `frontend/tests/`에 Vitest 테스트를 쓴다.** 컴포넌트에는 화면 연결만 남긴다.
    백엔드 API 응답 형식을 바꾸면 `frontend/app/types/convert.ts`도 같이 바꾼다. 백엔드 호출은 `utils/request.ts`의 `requestApi`를 거친다.
    composable의 테스트 대역은 옵션 객체로 받고, 컴포넌트에서는 반환값을 구조 분해해 쓴다. 세부 규칙은 `docs/frontend-conventions.md`.
11. **화면 스타일은 `frontend/app/assets/css/main.css`의 변수와 공통 클래스를 쓴다.** 색, 모서리, 그림자는 `:root` 변수로만 정하고
    컴포넌트에 색, 모서리, 그림자 값을 직접 쓰지 않는다. 새 값이 필요하면 변수를 먼저 추가한다. 버튼, 배지, 배너, 카드, 입력창은 `.btn`, `.badge`, `.banner`, `.card`, `.input`을 쓴다.
    컴포넌트의 `<style>`은 `scoped`로 쓰고 화면 배치만 둔다. `tests/styleConventions.test.ts`가 검사한다. 변환 결과 HTML의 인라인 스타일(5번 규칙, `StyleTheme`)과는 별개다.
12. 테스트를 `@Disabled`로 끄거나 검사를 약하게 바꿔서 통과시키지 않는다. 필요하면 이유를 들어 사용자와 상의한다.
13. 하네스(hook, `verify.sh`, 이 파일, 아키텍처/문서 테스트)를 바꾸면 `docs/harness.md`도 갱신한다.
14. **사용자가 보는 기능, 설정, 실행 방법, 의존성을 바꾸면 `README.md`도 같이 고친다.** 지원 블록 목록, 사용법 단계,
    기술 스택, 토큰·실행 방법이 실제와 맞는지 확인한다. 내부 리팩터링이나 테스트만 바꾼 경우는 제외한다.
15. **커밋과 push는 사용자가 요청할 때만 한다.** 메시지는 `docs/commit-convention.md` 형식(`<type>(<scope>): <제목>`)을 따른다.
16. **백엔드 코드는 `docs/backend-conventions.md`를 따른다.** 예외는 도메인 예외로 던지고 HTTP 상태는 `ApiExceptionHandler`에서만 정한다.
    서비스(`app`)는 흐름만 잇고 규칙은 `convert`, `notion`, `image`에 둔다. 구현이 하나뿐인 인터페이스는 만들지 않는다.
    기계로 검사할 수 있는 관례는 `ArchitectureTest`가 검사한다. 관례를 바꾸면 문서와 테스트를 같이 고친다.

## 코드 스타일

포맷은 도구가 맞춘다. Java는 spring-javaformat(`./gradlew format`), 프런트는 ESLint stylistic(`npm run lint:fix`).
그 밖에: DTO는 record, 주석과 사용자 메시지는 한국어, Vue는 `<script setup lang="ts">`와 TypeScript strict.
