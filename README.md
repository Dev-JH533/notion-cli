# notion-cli

노션 페이지 주소를 넣으면 Tistory 글쓰기 **HTML 모드**에 붙여넣을 HTML을 만들어 주는 개인용 도구입니다.

> **AI 학습용 개발 프로젝트입니다.**
> 설계, 코드, 테스트, 문서를 [Claude Code](https://claude.com/claude-code)(Anthropic)와 대화하며 만들었습니다.
> 사람은 요구사항과 결정을 정하고 결과를 확인했습니다. AI가 규칙을 지키도록 하는 장치(CLAUDE.md, hook, 자동 검증)는 [`docs/harness.md`](docs/harness.md)에 정리했습니다.

![HTML 편집기와 미리보기](docs/images/editor-preview.png)

<br>

## 만든 이유

- Tistory 글쓰기 Open API는 2024년 2월에 종료되어 자동 게시가 되지 않습니다. 그래서 변환한 HTML을 사람이 복사해 붙여넣는 방식을 씁니다.
- Tistory 스킨 CSS에 기대지 않도록 스타일은 모두 인라인으로 넣습니다.
- 노션 이미지 주소는 1시간 뒤 만료됩니다. 그래서 본문에는 번호가 적힌 자리표시 박스를 넣고, 이미지 파일은 같은 번호를 붙여 zip으로 내려받습니다.
- Tistory에 이미지를 올린 뒤 HTML을 다시 붙여넣으면, 올린 순서대로 이미지 줄을 박스 자리에 넣어 줍니다.

<br>

## 주요 기능

| 기능 | 설명 |
|---|---|
| 변환 | 노션 페이지 주소를 넣으면 인라인 스타일을 넣은 HTML을 만듭니다. 표, 목록, 콜아웃처럼 중첩된 블록은 줄을 나누고 들여써서 편집기에서 구조가 보입니다. |
| 편집과 미리보기 | 왼쪽 편집기에서 HTML을 고치면 오른쪽 미리보기에 반영됩니다. 커서 위치의 요소를 미리보기에서 강조하고, 미리보기에서 요소를 클릭하면 편집기가 그 HTML 위치로 이동합니다. 두 창 너비를 끌어서 바꿀 수 있습니다. |
| 경고 | 변환하지 못한 블록이나 내용이 빈 동기화 블록을 화면에 알립니다. |
| 이미지 zip | 본문 박스와 같은 번호를 붙인 이미지 파일을 zip으로 받습니다. SVG는 PNG로 바꿉니다. |
| 이미지 넣기 | Tistory에 올린 뒤 생긴 이미지 줄을 올린 순서대로 박스 자리에 넣습니다. 크기는 원본 비율에 맞춰 픽셀 값으로 정합니다. |

<br>

## 기술 스택

| 구분 | 사용 기술 |
|---|---|
| 백엔드 | Java 21, Spring Boot 4.2, Gradle(Kotlin DSL), RestClient, Jackson 3, JSVG(SVG → PNG 변환) |
| 프런트엔드 | Nuxt 4(SPA), Vue 3.5, TypeScript, CodeMirror 6 |
| 외부 API | Notion API (`Notion-Version: 2025-09-03`) |
| 테스트 | JUnit 6, ArchUnit, Golden 파일 테스트, Vitest |
| 코드 품질 | spring-javaformat, ESLint(@nuxt/eslint), vue-tsc |
| AI 개발 도구 | Claude Code (CLAUDE.md, hook으로 자동 검증) |

<br>

## 지원하는 노션 블록

문단, 제목(h1~h3), 구분선, 글머리 기호 목록, 번호 목록, 할 일 목록, 토글, 콜아웃, 표, 인용, 코드 블록, 북마크(링크 카드), 동기화 블록, 이미지(자리표시)를 변환합니다.
글 안의 노션 페이지 mention은 노션 링크를 빼고 페이지 제목 글자만 남깁니다.
코드 블록에는 언어 이름만 넣습니다. 발행 글의 구문 색상은 블로그에 있는 highlight.js가 그 언어에 맞게 칠합니다. highlight.js는 Tistory 플러그인이나 스킨에 들어 있을 수 있습니다. 둘 다 없으면 코드는 색 없이 보입니다. 앱 미리보기에서는 색이 없습니다.
Mermaid 코드 블록은 `<code class="language-mermaid">`로 내보냅니다. 다이어그램으로 보려면 Tistory 스킨에 mermaid.js를 추가해야 합니다. 추가하지 않으면 코드 글자로 보입니다. 방법은 [사용법 4](#4-mermaid-다이어그램-표시-스킨-설정)에 있습니다.
지원하지 않는 블록은 화면에 경고로 표시합니다. 블록별 상태는 [`docs/block-mapping.md`](docs/block-mapping.md)에 있습니다.

<br>

## 시작하기

### 0. 준비 (Windows 기준)

아래 항목을 먼저 설치합니다. 설치한 뒤에는 새로 연 터미널에서 확인 명령이 동작해야 합니다.

| 항목 | 필요한 이유 | 확인 명령 |
|---|---|---|
| **JDK 21 이상** | 백엔드 빌드와 실행. JRE가 아니라 JDK여야 합니다(예: Eclipse Temurin 21, Oracle OpenJDK 21). | `java -version` |
| **`JAVA_HOME` 환경변수 (권장)** | 설정하면 Gradle과 `run.bat`이 이 경로의 JDK를 씁니다. 없으면 `Path`에서 찾은 `java`를 씁니다. PC에 JDK가 여러 개 있다면 21을 확실히 쓰도록 설정합니다. JDK 설치 폴더(예: `C:\Program Files\Java\jdk-21`)를 넣고 `%JAVA_HOME%\bin`을 `Path`에 추가합니다. | `echo %JAVA_HOME%` |
| **Node.js 22.22.3 이상** | 프런트엔드 실행. 설치하면 **npm**도 함께 설치됩니다. Nuxt 4.7이 쓸 수 있는 버전은 22.22.3 이상(22), 24.15.0 이상(24), 26 이상입니다. 23, 25 같은 홀수 버전은 쓸 수 없으므로 LTS 버전을 설치합니다. | `node -v`, `npm -v` |
| **인터넷 연결** | 처음 빌드할 때 Gradle, Java 라이브러리, npm 패키지를 내려받습니다. 변환할 때는 Notion API에 접속합니다. | |
| **포트 8080, 3000** | 백엔드는 8080, 프런트엔드는 3000을 씁니다. 다른 프로그램이 쓰고 있으면 실행할 수 없습니다. | `run.bat 1` |
| **Notion 토큰** | 노션 페이지 조회. 발급 방법은 아래 1번에 있습니다. | `run.bat 1` |

따로 설치하지 않아도 되는 것:

- **Gradle**: 저장소의 `gradlew.bat`(Gradle Wrapper)이 맞는 버전을 내려받아 씁니다.
- **PowerShell**: `run.bat`은 Windows 10/11에 기본으로 들어 있는 Windows PowerShell 5.1을 씁니다. 실행 정책(ExecutionPolicy) 설정은 바꾸지 않아도 됩니다.

개발까지 하려면 **Git for Windows**가 필요합니다. 저장소를 받을 때 쓰고, 함께 설치되는 Git Bash로 `scripts/verify.sh`를 실행합니다.

macOS나 Linux에서도 JDK 21과 위 버전의 Node.js가 있으면 실행할 수 있습니다. 다만 `run.bat`은 쓸 수 없으므로 아래 3번의 직접 실행 방법을 씁니다.

### 1. Notion 토큰 발급

1. https://www.notion.so/profile/integrations 에 접속합니다. 노션 화면에서는 **개발자 도구** 메뉴로 들어가도 같은 화면이 열립니다.
2. **신규 연결**(New integration)을 누릅니다. 이름을 정하고, 페이지가 있는 워크스페이스를 고른 뒤 유형은 **내부(Internal)** 로 둡니다.
3. 만든 연결의 **API 토큰**(`ntn_`으로 시작)을 복사합니다. 이 값은 다른 사람에게 보여 주지 않습니다.
4. 같은 화면의 **콘텐츠 사용 권한** 탭에서 변환할 페이지를 추가합니다.
   - 노션 페이지 오른쪽 위 `…` 메뉴 → **연결**에서 만든 연결을 추가해도 됩니다.
   - 권한을 준 페이지의 하위 페이지에도 접근할 수 있습니다.
   - 권한이 없는 페이지를 변환하면 "페이지를 찾지 못했습니다" 오류가 납니다.

### 2. 토큰 등록

저장소 루트에서 `.env.example`을 `.env`로 복사하고 토큰을 넣습니다.

```bash
cp .env.example .env
```

```properties
NOTION_TOKEN=ntn_여기에_복사한_토큰
```

`.env`는 `.gitignore`에 들어 있어 커밋되지 않습니다. 백엔드는 실행할 때 이 파일을 읽습니다.

### 3. 실행

Windows에서는 저장소 루트의 `run.bat`을 실행하고 번호를 고릅니다.

![run.bat 메뉴 화면](docs/images/run-menu.png)

메뉴 위쪽에는 백엔드와 프런트엔드가 지금 실행 중인지 표시됩니다.

- **메뉴로 실행:** 탐색기에서 `run.bat`을 더블클릭합니다. cmd나 PowerShell 터미널에서 `.\run.bat`을 실행해도 됩니다.
- **번호를 바로 지정:** `run.bat 1`, `run.bat 2`, `run.bat 3`, `run.bat 4`처럼 번호를 인자로 주면 메뉴 없이 그 단계만 실행합니다.
- **키보드 입력을 받을 수 없는 곳:** Claude Code 프롬프트의 `!` 명령처럼 키보드 입력을 받을 수 없는 곳에서는 메뉴를 쓸 수 없습니다. 이때는 `! ./run.bat 2`처럼 번호를 함께 줍니다. 번호 없이 실행하면 사용법만 출력하고 끝납니다.

| 번호 | 하는 일 |
|---|---|
| 1 | 환경설정을 점검합니다. `.env`와 `NOTION_TOKEN` 값 형식, JDK 21 이상, Node.js 버전(위 준비 표 기준), 포트 8080·3000 사용 여부를 봅니다. 토큰 값은 화면에 출력하지 않습니다. |
| 2 | 1번 점검을 통과하면 실행 중인 백엔드와 프런트엔드를 먼저 종료해 포트를 반납합니다. 그다음 백엔드를 `gradlew bootJar`로 다시 빌드하고 프런트엔드 의존성을 `npm install`로 설치합니다. 마지막으로 백엔드(jar)와 프런트엔드(`npm run dev`)를 창 없이 백그라운드에서 실행하고 브라우저를 엽니다. 이미 실행 중일 때 고르면 재빌드 후 재시작이 됩니다. |
| 3 | 2번으로 실행한 백엔드와 프런트엔드를 종료합니다. 포트 8080·3000을 java나 node가 아직 쓰고 있으면 그 프로세스도 종료합니다. 다른 프로그램이 쓰는 포트는 건드리지 않습니다. |
| 4 | 백엔드와 프런트엔드 로그의 마지막 30줄을 보여 줍니다. |

2번으로 실행하면 터미널 창이 뜨지 않습니다. 실행 로그는 `logs/backend.log`와 `logs/frontend.log`에 쌓이고, 2번을 다시 실행할 때마다 새로 씁니다. 실행에 실패하면 2번 화면에 해당 로그의 마지막 부분이 함께 나옵니다. `logs/`는 커밋하지 않습니다.

실제 동작은 `scripts/run.ps1`에 있습니다. `run.bat`은 이 스크립트를 PowerShell로 부르기만 합니다.

직접 실행하려면 터미널 두 개에서 각각 실행합니다.

```bash
cd backend && ./gradlew bootRun     # http://localhost:8080
cd frontend && npm install && npm run dev   # http://localhost:3000
```

<br>

## 사용법

전체 흐름은 다음과 같습니다.

1. 노션 페이지를 변환해 HTML을 Tistory에 붙여넣습니다.
2. 이미지 zip을 받아 Tistory에 번호 순서대로 올립니다.
3. Tistory HTML을 이 도구에 붙여넣어 이미지를 제자리에 넣고, 결과를 다시 Tistory에 붙여넣습니다.

### 1. 변환하고 Tistory에 붙여넣기

1. 브라우저에서 http://localhost:3000 을 엽니다. 첫 화면에 사용 순서 세 단계와 노션 페이지 URL 복사 방법이 안내됩니다.
   - 노션 페이지 오른쪽 위 `…` 메뉴에서 **링크 복사**를 누르면 주소가 복사됩니다. 단축키는 `Ctrl+L`(Mac은 `⌘+L`)입니다.
2. 맨 위 입력란에 노션 페이지 주소(`https://app.notion.com/p/...` 또는 `https://www.notion.so/...`)를 넣고 **변환**을 누릅니다.
3. 왼쪽 **HTML 편집**과 오른쪽 **미리보기**가 나타납니다.
   - 왼쪽에서 HTML을 고치면 잠시 뒤 미리보기에 반영됩니다.
   - 편집기에서 커서를 두거나 드래그하면 그 위치에 해당하는 요소가 미리보기에서 파란 테두리로 강조됩니다.
   - 반대로 미리보기에서 요소를 클릭하면 편집기 커서가 그 요소의 시작 태그로 이동합니다. 글자를 드래그해 선택하거나 입력 직후 미리보기가 반영되기 전에는 이동하지 않습니다.
   - 두 창 사이의 막대를 끌면 너비를 바꿀 수 있습니다. 막대를 두 번 클릭하면 반반으로 돌아갑니다. 고른 너비는 브라우저에 기억됩니다.
   - 고친 내용을 버리려면 제목 오른쪽의 **되돌리기**를 누릅니다. 편집 내용은 브라우저에 저장되지 않습니다.
   - 이미지 자리에는 `📷 [이미지 01] 01_파일명` 처럼 번호가 적힌 빨간 점선 박스가 들어갑니다.
4. 지원하지 않는 블록이 있으면 제목 옆에 경고 개수가 붙고, 그 아래에 경고 목록이 표시됩니다.
5. 제목 오른쪽의 **HTML 복사**를 누릅니다.
6. Tistory 글쓰기 화면 오른쪽 위의 **기본모드**를 **HTML**로 바꾸고 붙여넣습니다.

이미지가 없는 글은 여기서 끝입니다.

### 2. 이미지 올리기

![이미지 목록과 이미지 넣기 입력칸](docs/images/image-panel.png)

1. 화면 아래 이미지 목록에서 **이미지 zip 받기**를 누르고 압축을 풉니다.
   - zip 안의 파일 이름은 본문 박스 번호와 같습니다(`01_파일명.png`, `02_파일명.png` …).
   - 목록에는 번호와 파일 이름만 작게 표시합니다. 긴 이름은 잘리며, 마우스를 올리면 전체 이름과 캡션이 보입니다.
   - 백엔드가 노션 페이지를 다시 조회해 받으므로, 변환하고 시간이 지나도 받을 수 있습니다.
   - Tistory는 SVG 업로드를 받지 않으므로 SVG는 PNG로 바꿔 넣습니다. 이때 글꼴은 고딕·명조·고정폭 기본 글꼴로 바뀝니다.
   - 외부 링크 이미지도 함께 받습니다. 받지 못한 이미지는 화면에 경고가 뜨고, zip 안의 `누락된_이미지.txt`에 사유와 원본 주소가 적힙니다.
2. Tistory 글쓰기 화면의 **사진** 버튼을 누르고, 압축을 푼 파일을 **번호 순서대로** 올립니다.
   - 여러 장을 한 번에 골라도 순서가 유지됩니다(2026-12-16 확인).
   - 이미지가 들어가는 위치는 신경 쓰지 않아도 됩니다. 커서 위치에 몰려 들어가도 다음 단계에서 제자리로 옮깁니다.

   ![Tistory 사진 버튼으로 여러 장 올리기](docs/images/tistory-upload.png)

3. Tistory를 HTML 모드로 보면 올린 이미지마다 `[##_Image|kage@…/img.png|alignCenter|width="100%"|_##]` 줄이 생겨 있습니다.
   - 이 줄에는 원래 파일 이름이 남지 않습니다(모두 `img.png`). 그래서 이 도구는 **올린 순서**로 박스 번호와 짝짓습니다.

   ![Tistory HTML 모드에 생긴 이미지 줄](docs/images/tistory-html-mode.png)

### 3. 이미지를 제자리에 넣기

1. Tistory HTML 모드에서 `Ctrl+A`, `Ctrl+C`로 내용을 전부 복사합니다.
2. 이 도구의 이미지 목록 아래 입력칸에 붙여넣고 **이미지 넣기**를 누릅니다.
   - 붙여넣은 내용에서 이미지 줄만 골라, n번째 줄을 편집기의 n번 박스 자리에 넣습니다. 박스는 사라지고 `<p>[##_Image|…|width="700" height="350"|캡션_##]</p>` 줄이 들어갑니다.
   - 크기는 변환할 때 읽어 둔 원본 크기로 정합니다. 폭은 원본 폭과 **최대 폭**(기본 700px, 입력칸 옆에서 변경) 중 작은 값이고, 높이는 비율대로 계산합니다.
     Tistory는 `width="100%"`이면 이미지를 보여 주지 않으므로 항상 픽셀 값을 씁니다.
   - 노션 이미지에 캡션이 있으면 이미지 줄의 캡션 칸에 넣습니다.
   - 미리보기에서는 이미지 대신 이미지 줄 글자가 보입니다. 실제 이미지는 Tistory에서만 보입니다.

   ![이미지 넣기를 누른 뒤 나오는 안내](docs/images/image-inserted.png)

3. 제목 오른쪽의 **HTML 복사**를 누릅니다.
4. Tistory HTML 모드에서 `Ctrl+A`로 내용을 전부 선택하고 붙여넣어 바꿉니다. 기본모드로 돌아가 이미지가 제자리에 있는지 확인합니다.
   - Tistory에서 본문을 직접 고친 내용이 있었다면 이때 사라집니다. 본문 수정은 이 도구의 편집기에서 합니다.

다음 경우에는 화면에 경고가 뜹니다.

| 경고 | 원인과 처리 |
|---|---|
| 올린 이미지 수와 박스 수가 다름 | 앞에서부터 순서대로 넣습니다. 남은 박스는 직접 처리합니다. |
| 박스를 찾지 못함 | 편집기에서 박스를 지운 경우입니다. 그 번호의 이미지는 넣지 않습니다. |
| 원본 크기를 모름 | 변환 직후 노션 이미지를 불러오지 못한 경우입니다. 폭만 넣으니 Tistory에서 확인합니다. |

zip에서 빠진 이미지가 있으면 그 뒤 번호가 하나씩 어긋납니다. 이 경우는 경고로 잡지 못하므로, 빠진 번호의 박스를 편집기에서 먼저 지우지 말고 직접 처리합니다.
직접 넣으려면 박스 안 안내 문구 자리에 이미지 줄을 `<p>`로 감싸 넣고, `width="100%"`를 `width="700" height="400"`처럼 한 칸에 공백으로 이어 쓴 픽셀 값으로 바꿉니다.

### 4. Mermaid 다이어그램 표시 (스킨 설정)

노션의 Mermaid 코드 블록을 다이어그램으로 보려면 Tistory 스킨에 mermaid.js를 한 번 추가해야 합니다.
추가하지 않으면 Mermaid 블록은 코드 글자로 보입니다.

1. Tistory 블로그 관리 → 꾸미기 → 스킨 편집 → html 편집을 엽니다.
2. HTML 탭에서 `</body>` 바로 앞에 아래 스크립트를 넣고 적용합니다.

```html
<!-- CUSTOM: Mermaid 다이어그램 지원 -->
<script type="module">
  import mermaid from "https://cdn.jsdelivr.net/npm/mermaid@10/dist/mermaid.esm.min.mjs";

  const renderMermaid = () => {
    document.querySelectorAll("pre code.language-mermaid").forEach((code) => {
      const pre = code.closest("pre");
      const div = document.createElement("div");
      div.className = "mermaid";
      // highlight.js가 감싼 <span>이 있어도 textContent로 원본 코드만 꺼낸다
      div.textContent = code.textContent;
      pre.replaceWith(div);
    });

    const isDark = document.documentElement.classList.contains("dark");
    mermaid.initialize({
      startOnLoad: false,
      theme: isDark ? "dark" : "default",
      securityLevel: "loose",
    });
    mermaid.run({ querySelector: ".mermaid:not([data-processed=\"true\"])" });
  };

  window.addEventListener("load", renderMermaid);
</script>
```

- 스크립트는 `pre code.language-mermaid`를 찾아 다이어그램으로 바꿉니다. 변환기는 Mermaid 블록을 이 class로 내보냅니다.
- 다크 모드는 `<html>`의 `dark` class로 판단합니다. 스킨이 다크 모드를 다른 방식으로 표시하면 이 줄을 스킨에 맞게 고칩니다.
- `securityLevel: "loose"`는 다이어그램 안의 HTML과 클릭 이벤트를 허용합니다. 필요 없으면 `"strict"`로 바꿔도 됩니다.

<br>

## 개발

- 개발 규칙과 명령: [`CLAUDE.md`](CLAUDE.md)
- 전체 검증: `scripts/verify.sh` (백엔드 테스트, 포맷 검사, hook 테스트, 프런트 린트·타입 검사·테스트)
- 구조와 의존 방향: [`docs/architecture.md`](docs/architecture.md)
- 설계 결정: [`docs/decisions/`](docs/decisions/)
- Tistory에서 확인한 HTML 요소: [`docs/tistory-compat.md`](docs/tistory-compat.md)
- 커밋 메시지 규칙: [`docs/commit-convention.md`](docs/commit-convention.md)
