# 백엔드 작성 관례

백엔드 코드를 새로 쓰거나 고칠 때 따르는 규칙이다. 누가 작성해도 기존 코드와 같은 모양이 나오게 하려고 정리했다.
패키지 의존 방향은 `architecture.md`, 블록 변환 규칙은 `block-mapping.md`에 있다.
이 문서의 규칙 중 기계로 검사할 수 있는 것은 `ArchitectureTest`가 검사한다(맨 아래 표).

## 새 코드를 어디에 둘까

| 만들려는 것 | 위치 | 예 |
|---|---|---|
| HTTP 엔드포인트, 요청·응답 DTO | `api` | `ConvertController`, `ConvertRequest` |
| 예외를 HTTP 응답으로 바꾸는 규칙 | `api.ApiExceptionHandler` | |
| 여러 모듈을 순서대로 잇는 흐름 | `app`의 `<기능>Service` | `ConvertService`, `ImageZipService` |
| Notion API 호출, 응답 JSON 해석 | `notion` | `NotionClient`, `BlockTreeLoader` |
| Notion 블록 → HTML 변환 규칙 | `convert`, `convert.renderer` | `HtmlConverter`, `CodeRenderer` |
| 외부 URL에서 파일 받기, 파일 가공 | `image` | `ImageDownloader`, `SvgRasterizer` |
| 개발자만 쓰는 명령 | `devtools` | `FixtureCapture` |

어디에도 맞지 않는 새 외부 연동(예: 다른 서비스 API)이 생기면 `notion`, `image`처럼 새 패키지를 만든다.
그 패키지는 다른 프로젝트 패키지를 모르게 두고, 잇는 일은 `app`이 한다. 새 패키지를 만들면 `architecture.md` 표와 `ArchitectureTest`에 경계를 추가한다.

## 계층별 책임

**`api` (컨트롤러)**
- 요청을 받아 `app` 서비스 메서드 하나를 부르고, 결과를 응답 DTO로 옮긴다. 그 밖의 판단은 하지 않는다.
- 입력 형식 검사는 Bean Validation(`@Valid`, `@NotBlank`)으로 한다.
- 요청·응답 DTO는 컨트롤러 안의 `record`로 둔다. 다른 곳에서 쓰기 시작하면 따로 뺀다.
- 응답 형식을 바꾸면 `frontend/app/types/convert.ts`도 바꾼다.

**`app` (서비스)**
- 파싱 → 조회 → 변환 → 가공 순서를 잇는다. 어떤 블록을 어떻게 그릴지 같은 규칙은 여기에 쓰지 않는다.
- 규칙이 생기면 그 규칙이 속한 모듈(`convert`, `notion`, `image`)에 두고, 서비스는 그것을 부른다.
  이유: 변환 규칙은 Spring 없이 golden 테스트로 검증해야 한다(CLAUDE.md 3번 규칙).
- 여러 모듈의 결과를 합치면서 생기는 판단은 서비스에 둔다. 예: 이미지 하나가 실패하면 건너뛰고 누락 목록에 적기(`ImageZipService`).

**`notion`, `image`, `convert` (모듈)**
- 실제 일을 하는 곳이다. 각 모듈은 서로를 모른다(`convert`는 `notion.model`만 안다).
- Spring 빈이 필요하면 `@Component`를 쓴다. `@Service`는 `app`에만 쓴다.
- 상태가 없는 기능은 `final` 클래스와 `static` 메서드로 둔다. 예: `PageIdParser`, `ImageZipWriter`, `StyleTheme`.

## 예외 처리

1. **예외를 던지는 쪽은 상태 코드를 모른다.** 서비스와 모듈은 의미가 드러나는 예외를 던진다.
   HTTP 상태 코드는 `ApiExceptionHandler` 한 곳에서 정한다. `ResponseStatusException`과 컨트롤러 안의 `@ExceptionHandler`는 쓰지 않는다.
2. **프로젝트 예외는 `RuntimeException`을 상속한다.** 이름은 `<원인>Exception`이고, 그 예외가 생기는 패키지에 둔다.
   예: `notion.NotionApiException`, `image.ImageDownloadException`, `app.NoImagesException`.
3. **메시지는 사용자에게 그대로 보여 줄 한국어 문장이다.** 프런트가 응답의 `detail`을 화면에 띄운다.
   토큰 값, 스택 정보, 내부 클래스 이름은 넣지 않는다. 사용자가 할 일이 있으면 적는다("페이지가 integration에 공유되어 있는지 확인하세요").
4. **응답 형식은 `ProblemDetail`이다.** 새 예외를 만들면 `ApiExceptionHandler`에 처리 메서드를 추가하고 `ConvertControllerTest`처럼 상태 코드와 `detail`을 검사한다.
5. **잡아서 삼키지 않는다.** 예외를 잡는 곳은 두 경우뿐이다.
   - 외부 라이브러리 예외를 프로젝트 예외로 바꿀 때(`NotionClient`, `ImageDownloader`).
   - 실패를 결과의 일부로 다룰 때(이미지 하나 실패 → 누락 목록). 이때도 사유는 남긴다.
6. **변환(`convert`)에서는 예외 대신 경고를 남긴다.** 지원하지 않거나 비어 있는 블록은 `ctx.warn(...)`을 부르고 건너뛴다. 페이지 전체 변환을 실패시키지 않는다.

현재 상태 코드 매핑:

| 예외 | 상태 | 뜻 |
|---|---|---|
| `IllegalArgumentException` | 400 | 입력 URL 형식 오류 (`PageIdParser`) |
| `NoImagesException` | 404 | zip을 요청했는데 이미지가 없음 |
| `NotionApiException` 401, 404 | 같은 코드 | 토큰 오류, 페이지 미공유 |
| `NotionApiException` 그 밖 | 502 | Notion 장애, 연결 실패, 토큰 미설정 |

### 아직 맞추지 못한 부분

아래는 위 규칙과 현재 코드가 다른 곳이다. 새 코드는 이 부분을 따라 하지 말고 위 규칙을 따른다. 고치면 이 목록에서 지운다.

- `IllegalArgumentException` 전체를 400으로 바꾼다. 라이브러리나 버그에서 난 IAE도 400으로 나간다. `PageIdParser`가 전용 예외를 던지게 바꿔야 한다.
- `@Valid` 실패(`MethodArgumentNotValidException`)와 예상하지 못한 예외(500)는 advice가 처리하지 않는다. Spring Boot 기본 오류 JSON이 나가서 `detail`이 없다.
- Notion 401(서버 토큰 오류)이 클라이언트에게도 401로 나간다. 토큰 미설정(`status=0`)은 서버 설정 문제인데 502로 나간다.

## 의존성 주입과 테스트 대역

- 생성자 주입만 쓴다. 필드 주입(`@Autowired` 필드)은 쓰지 않는다.
- 테스트에서 바꿔 넣을 것이 있으면 package-private 생성자를 하나 더 두고 `/** 테스트용: ... */` 주석을 단다.
  Spring이 쓸 public 생성자에는 `@Autowired`를 붙여 어느 생성자를 쓰는지 분명히 한다. 예: `NotionClient`(`RestClient.Builder`, `Sleeper`), `ImageDownloader`.
- 설정값은 `@ConfigurationProperties` record로 받는다(`NotionProperties`). `@Value`를 흩어 쓰지 않는다.

## 추상화 기준

- 구현이 하나뿐이면 인터페이스를 만들지 않는다. `XxxService` + `XxxServiceImpl` 구조를 쓰지 않는다.
- 인터페이스는 구현이 여럿이고 계속 늘어나는 곳에만 둔다. 지금은 `BlockRenderer` 하나다.
- 테스트를 위한 함수형 인터페이스(`NotionClient.Sleeper`)는 클래스 안에 package-private으로 둔다.
- 범용 유틸 패키지(`util`, `common`)를 만들지 않는다. 함수는 쓰는 모듈 안에 둔다(`convert.Html`).

## 트랜잭션

DB가 없고 `spring-tx` 의존성도 없다. 모든 작업은 Notion 조회와 외부 다운로드라서 `@Transactional`을 쓰지 않는다.
외부 호출의 실패는 재시도(`NotionClient`의 429 처리)와 실패 격리(이미지 누락 목록)로 다룬다.

DB를 도입하게 되면 먼저 `decisions/`에 결정 기록을 쓴다. 그때 트랜잭션 규칙(서비스 클래스에 `@Transactional(readOnly = true)` 기본, 쓰기 메서드에만 `@Transactional`)을
이 문서와 `ArchitectureTest`에 추가한다.

## 이름

| 대상 | 규칙 | 예 |
|---|---|---|
| 컨트롤러 | `<자원>Controller` | `ConvertController` |
| 서비스 | `<기능>Service`, `app` 패키지 | `ImageZipService` |
| 블록 변환기 | `<블록 유형>Renderer`, `convert.renderer` 패키지 | `ToDoRenderer` |
| 외부 호출 | `<대상>Client`, `<대상>Downloader` | `NotionClient` |
| 문자열 해석 | `<대상>Parser`, 메서드 `parse` | `PageIdParser` |
| 예외 | `<원인>Exception` | `NoImagesException` |
| 결과 묶음 | 명사 record | `ConversionResult`, `ImageZip` |

- 메서드 이름은 하는 일을 그대로 쓴다. 외부 호출이 일어나면 이름에서 드러나게 한다(`load`, `retrieve`, `download`).
- 주석과 사용자 메시지는 한국어로 쓴다. 주석에는 "무엇"보다 "왜"를 쓰고, 근거가 되는 결정 문서 번호를 붙인다(`docs/decisions/0005`).

## 테스트

| 대상 | 방식 | 예 |
|---|---|---|
| 컨트롤러 | `@WebMvcTest` + `@MockitoBean` 서비스. 상태 코드, 헤더, `detail` 검사 | `ConvertControllerTest` |
| 서비스 | Spring 없이 테스트용 생성자로 대역을 넣음 | `ImageZipServiceTest` |
| HTTP 클라이언트 | `MockRestServiceServer`를 묶은 `RestClient.Builder` | `BlockTreeLoaderTest`, `ImageDownloaderTest` |
| 변환 규칙 | golden 케이스(`golden/<케이스>/input.json`) | `GoldenFileTest` |
| 순수 함수 | 일반 JUnit | `PageIdParserTest`, `SyntaxHighlighterTest` |

테스트 메서드 이름은 기대하는 동작을 영어 문장으로 쓴다. 예: `pageWithoutImagesIs404`.

## 자동 검사 대응표

| 규칙 | 검사 |
|---|---|
| 컨트롤러, advice는 `api`에만 | `ArchitectureTest.webAnnotationsOnlyInApi` |
| `@ExceptionHandler`는 `@RestControllerAdvice` 안에만 | `exceptionHandlersOnlyInAdvice` |
| `ResponseStatusException` 금지 | `noResponseStatusException` |
| 프로젝트 예외는 unchecked | `exceptionsAreUnchecked` |
| `@Service`는 `app`에, 이름은 `Service`로 끝남 | `servicesOnlyInApp` |
| 필드 주입 금지 | `noFieldInjection` |
| `Impl` 접미사 금지 | `noImplSuffix` |
| 컨트롤러는 `notion`, `image`를 직접 쓰지 않음(예외 클래스 제외) | `apiGoesThroughApp` |
| `BlockRenderer` 구현의 위치와 이름 | `renderersLiveInRendererPackage` |
| 예외 메시지 내용, 서비스에 규칙을 넣지 않기, 테스트 방식 | 자동 검사 없음. 이 문서와 리뷰로 지킨다 |
