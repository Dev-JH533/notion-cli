# 하네스 구성

이 프로젝트는 Claude Code가 주로 작업한다. 규칙을 문서에만 적으면 지켜지지 않을 수 있다.
그래서 중요한 규칙은 자동으로 검사하거나 막는 장치로 만들어 두었다.
이 문서는 각 장치가 무엇을 하는지와 바꾸는 방법을 설명한다.

## 한눈에 보기

| 장치 | 위치 | 하는 일 |
|---|---|---|
| CLAUDE.md | 루트 | Claude가 세션 시작 때 읽는 작업 안내서. 명령, 규칙, 문서 위치. 기능·설정을 바꾸면 README도 고치는 규칙(자동 검사 없음), 화면 스타일은 `main.css` 변수와 공통 클래스를 쓰는 규칙 포함 |
| 전체 검증 | `scripts/verify.sh` | 아래 검사를 한 번에 실행. 하나라도 실패하면 실패 |
| Stop hook | `.claude/hooks/verify-on-stop.sh` | Claude가 작업을 끝내려 할 때 verify 실행. 실패하면 종료를 막고 실패 내용을 돌려줌 |
| 비밀값 차단 hook | `.claude/hooks/guard-secrets.js` | 셸 명령으로 `.env` 파일이나 `NOTION_TOKEN` 값을 읽으려 하면 거부 |
| 권한 설정 | `.claude/settings.json` | `.env` 읽기/수정 금지, 자주 쓰는 검증 명령은 승인 없이 허용 |
| golden 테스트 | `backend/.../GoldenFileTest` | 블록 JSON → HTML 출력이 기대값과 같은지 |
| HTML 정리 테스트 | `backend/.../HtmlFormatterTest` | 줄 나누기와 들여쓰기가 모든 golden 케이스에서 블록 경계의 공백만 바꾸는지, `<pre>` 안을 건드리지 않는지, 두 번 정리해도 같은지 |
| 아키텍처 테스트 | `backend/.../ArchitectureTest` | 패키지 의존 방향 (`convert`는 순수 Java, `image`는 다른 프로젝트 패키지를 모름, `api`는 `app`을 거침 등)과 백엔드 작성 관례 (컨트롤러·advice 위치, `@ExceptionHandler`는 advice에만, `ResponseStatusException` 금지, 예외는 unchecked, `@Service`는 `app`에만, 필드 주입·`Impl` 금지, renderer 위치와 이름). 규칙 목록은 `docs/backend-conventions.md` 맨 아래 표 |
| 프런트 작성 관례 | `docs/frontend-conventions.md` | 컴포넌트와 composable의 경계, 백엔드 호출(`requestApi`), import, 스타일, 이름, 테스트 방식 |
| 화면 스타일 검사 | `frontend/tests/styleConventions.test.ts` | 컴포넌트와 `main.css` 클래스가 색, 모서리, 그림자 값을 직접 쓰지 않고 `:root` 변수를 쓰는지, 컴포넌트 `<style>`이 `scoped`인지 |
| 백엔드 작성 관례 | `docs/backend-conventions.md` | 새 코드 위치, 계층별 책임, 예외 처리, 주입, 추상화, 이름, 테스트 방식. 자동 검사가 없는 규칙도 여기에 적는다 |
| 문서 일치 테스트 | `backend/.../DocsConsistencyTest` | `block-mapping.md` ✅ 목록과 등록된 renderer가 같은지, 모든 renderer에 golden 케이스가 있는지 |
| 조회 로직 테스트 | `backend/.../BlockTreeLoaderTest` | 페이지네이션, 하위 블록 재귀, 동기화 블록, 429 재시도, 오류 메시지(응답 원문을 넣지 않음), 연결 실패와 응답 해석 실패 |
| 이미지 zip 테스트 | `backend/.../image/*Test`, `ImageZipServiceTest`, `ConvertControllerTest` | 토큰 없이 다운로드, 만료·오류 처리, zip 항목 순서와 누락 목록, 같은 입력 → 같은 zip, SVG → PNG 변환과 한글 글꼴, 응답 헤더와 404/400 |
| fixture 정리 테스트 | `backend/.../FixtureSanitizerTest` | 작성자, ID, 만료 URL이 지워지는지 |
| 프런트 로직 테스트 | `frontend/tests/` (Vitest) | 변환 요청과 오류 메시지, 편집 상태(수정됨, 되돌리기), 미리보기 지연 반영, 소스 위치 ↔ 미리보기 요소 연결(입력 중·드래그 선택이면 무시)과 스크롤 위치, 창 닫기 경고, 클립보드 복사, 너비 조절, 이미지 zip 받기(파일 이름, 오류 메시지, 중복 요청), 이미지 넣기 |
| hook 판정 테스트 | `.claude/hooks/guard-secrets.test.js` | 차단 hook이 막을 것만 막는지 |
| fixture 도구 | `./gradlew captureFixture` | 실제 노션 페이지를 정리된 golden 입력으로 저장 |
| 포맷/린트 | spring-javaformat, ESLint | 코드 스타일을 도구가 강제. 경고도 실패로 처리 |
| 커밋 메시지 규칙 | `docs/commit-convention.md` | Conventional Commits 형식. 지금은 문서 규칙이며 자동 검사는 없음 |

## verify.sh가 검사하는 것

1. `./gradlew check`: Java 포맷 검사, 컴파일, 백엔드 전체 테스트
2. `node --test .claude/hooks`: hook 판정 테스트
3. `npm run lint`: ESLint (경고 0개)
4. `npm run typecheck`: Vue/TypeScript 타입 검사
5. `npm test`: 프런트 로직 테스트와 화면 스타일 검사 (Vitest)
6. `--full`을 주면 `nuxt build`까지

## Stop hook 동작

- 마지막으로 통과한 뒤 파일이 바뀌지 않았으면 바로 통과한다. 질문에 답만 한 경우에는 기다리지 않는다.
- 파일이 바뀌었으면 verify를 실행한다. 보통 10~20초 걸린다.
- 실패하면 Claude가 멈추지 못하고 실패 내용(마지막 120줄)을 받아 고친다.
  Claude Code가 연속 차단 횟수를 제한하므로 무한 반복되지 않는다.
- 통과 기록은 `.claude/hooks/.state/`에 있다(git 제외). 지우면 다음 종료 때 다시 검사한다.

## 비밀값 차단 hook 동작

- 셸 명령에 `.env` 파일 이름(`.env.example`은 제외)이나 `$NOTION_TOKEN` 같은 값 참조가 있으면 거부한다.
- heredoc 본문(`<<'EOF'` … `EOF`)은 파일에 쓰는 글이라 검사하지 않는다. 문서에 이 이름을 적는 작업은 막히지 않는다.
- `.env.example`을 `.env`로 복사하는 일도 막힌다. 이 작업은 사용자가 직접 한다.

## 검사가 자동으로 돌지 않는 경우

Stop hook은 Claude Code 세션에서만 실행된다. 사람이 직접 편집하거나 다른 도구로 작업하면 아무것도 자동으로 돌지 않는다.
이 경우 커밋 전에 `scripts/verify.sh`를 직접 실행한다. git hook이나 CI는 아직 없다.

## 직접 확인하거나 바꾸는 법

- Claude Code에서 `/hooks`를 입력하면 등록된 hook을 볼 수 있다.
- hook을 잠시 끄고 싶으면 `.claude/settings.local.json`(git 제외)에 `"disableAllHooks": true`를 넣는다.
- 검사 항목을 늘리려면 `scripts/verify.sh`에 단계를 추가한다. Stop hook은 이 스크립트만 부르므로 따로 고칠 필요가 없다.

## 실제 노션 페이지로 테스트 케이스 만들기

```
cd backend
./gradlew captureFixture -Purl=<노션 페이지 URL> -Pcase=<케이스 이름>   # 본문 가리기: -PmaskText=true
./gradlew test        # 기대값 파일이 없으면 만들고 한 번 실패한다 (검토하라는 뜻)
./gradlew test        # 검토 후 다시 실행하면 통과
```

저장할 때 블록 ID는 b1, b2…로 바뀌고 작성자, 시각, 부모 정보, 업로드 파일 URL의 서명값은 지워진다.
본문 글자는 그대로 남으므로 공개 저장소에 올릴 페이지라면 `-PmaskText=true`를 쓴다.
