# 프런트엔드 작성 관례

프런트 코드를 새로 쓰거나 고칠 때 따르는 규칙이다. 누가 작성해도 기존 코드와 같은 모양이 나오게 하려고 정리했다.
파일별 역할은 `architecture.md`의 프런트엔드 표에 있다. 규칙 중 기계로 검사할 수 있는 것은 맨 아래 표에 적었다.

## 새 코드를 어디에 둘까

| 만들려는 것 | 위치 | 예 |
|---|---|---|
| 백엔드 호출, 문자열·숫자 계산 같은 순수 함수 | `app/utils/` | `convert.ts`, `imageInsert.ts` |
| 화면 상태(ref)와 그 상태를 바꾸는 함수 | `app/composables/use<이름>.ts` | `useConvert`, `useImageZip` |
| 화면 한 영역의 마크업과 배치 | `app/components/<이름>.vue` | `ImagePanel`, `DocBar` |
| 영역들을 배치하고 서로 잇기 | `app/app.vue` | |
| 백엔드 응답·오류 타입 | `app/types/convert.ts` | `ConvertResponse`, `ProblemDetail` |
| 색, 모서리, 그림자 값과 공통 클래스 | `app/assets/css/main.css` | `--accent`, `.btn`, `.input` |

화면은 하나다. `pages/`와 라우터를 쓰지 않는다. 두 번째 화면이 필요해지면 `decisions/`에 결정 기록을 먼저 쓴다.

## 컴포넌트

- `<script setup lang="ts">`를 쓴다.
- 컴포넌트에는 화면 연결만 둔다. 조건 판단, 계산, 요청, 타이머는 composable이나 utils로 뺀다.
  컴포넌트 안에 남겨도 되는 것: 이벤트를 composable 함수에 넘기기, `confirm()` 같은 브라우저 확인 창, DOM 클래스 붙이기와 스크롤처럼 화면 요소를 직접 만지는 몇 줄.
- 부모와는 props, `defineModel`(v-model), emit으로만 주고받는다. `defineExpose`로 내부 함수를 꺼내 쓰지 않는다.
  - 예외: `HtmlEditor`의 `revealAt(pos)`. 미리보기를 클릭할 때 한 번 커서를 옮기고 스크롤하는 명령이라 상태로 표현하기 어렵다.
    prop으로 위치를 넘기면 같은 위치를 다시 클릭했을 때 값이 바뀌지 않아 동작하지 않는다. 그래서 `EditorWorkspace`가 template ref로 이 함수만 부른다.
    `defineExpose`는 이렇게 DOM이나 CodeMirror에 한 번 내리는 명령에만 쓴다. 새로 꺼내는 함수가 생기면 이 예외 목록에 추가한다.
- 영역 하나가 자기 상태를 가지면 그 composable을 그 컴포넌트 안에서 부른다. 예: 이미지 zip 상태는 `ImagePanel`이 가진다.
  여러 영역이 같이 쓰는 상태(변환 결과, 편집 중인 HTML)만 `app.vue`가 가진다.
- 상태 관리 라이브러리(Pinia)와 Nuxt `useState`는 쓰지 않는다. 화면이 하나라서 props와 composable로 충분하다.
- `v-html`은 미리보기(`EditorWorkspace`) 한 곳에서만 쓴다. 쓰는 곳에는 eslint 예외 주석과 이유를 단다.

## composable

- 이름은 `use<이름>`이고, 파일 하나에 하나를 둔다.
- 테스트에서 바꿔 넣을 것(요청 함수, 저장 함수, 저장소)은 **옵션 객체 하나**로 받는다. 기본값은 실제 구현이다.
  ```ts
  export function useImageZip(options: { fetchZip?: ..., save?: ... } = {}) {
    const { fetchZip = fetchImageZip, save = saveBlob } = options
  ```
- 반환값은 ref와 함수를 담은 객체다. 컴포넌트에서는 **구조 분해해서** 쓴다. 템플릿에 `.value`를 쓰지 않기 위해서다.
  이름이 겹치면 구조 분해할 때 이름을 바꾼다(`const { error: zipError } = useImageZip()`).
- 실패는 throw하지 않고 `error` ref에 사용자에게 보여 줄 문장으로 남긴다.
- 타이머와 window 이벤트는 `onScopeDispose`에서 정리한다.

## 백엔드 호출

- 모든 호출은 `utils/request.ts`의 `requestApi`를 거친다. 브라우저 `fetch`를 쓰고, 테스트에서는 `fetchFn`을 바꿔 넣는다.
  Nuxt의 `$fetch`, `useFetch`는 쓰지 않는다. Vitest가 Nuxt 없이 돌기 때문이다.
- 오류 응답은 백엔드 `ProblemDetail`이다. `requestApi`가 `detail`을 꺼내 `Error` 메시지로 던진다.
  `detail`이 없으면 "<실패 문장> (HTTP 상태)", 연결이 안 되면 "<실패 문장>. 백엔드가 실행 중인지 확인하세요."가 된다.
- 응답 타입은 `types/convert.ts`에 둔다. 백엔드 응답 형식을 바꾸면 이 파일도 같이 바꾼다(CLAUDE.md 10번 규칙).
- 경로와 헤더 이름 같은 상수는 백엔드의 어느 값과 맞추는지 주석으로 적는다(`MISSING_HEADER`).

## import

- `composables/`와 `utils/`는 모두 명시적으로 import한다. `vue`에서 `ref`, `computed`를 가져오고, 다른 파일은 상대 경로(`../utils/...`)로 가져온다.
  이유: Vitest는 Nuxt 없이 돌아서 자동 import가 동작하지 않는다.
- 컴포넌트는 Vue API(`ref`, `computed`, `watch`, `onMounted` …)와 컴포넌트를 Nuxt 자동 import로 쓴다.
  composable, utils, 타입은 `~/composables/...`, `~/utils/...`, `~/types/...`로 명시해 import한다. 어디서 왔는지 바로 보이게 하려는 것이다.

## 스타일

- 색, 모서리, 그림자 값은 `main.css`의 `:root` 변수로만 정한다. 컴포넌트와 `main.css`의 클래스는 `var(--...)`만 쓴다.
  새 값이 필요하면 변수를 먼저 추가한다.
- 버튼, 배지, 배너, 카드, 입력창은 공통 클래스 `.btn`, `.badge`, `.banner`, `.card`, `.input`을 쓴다.
  컴포넌트에서는 크기와 여백만 덧붙인다.
- 컴포넌트의 `<style>`은 `scoped`로 쓰고 화면 배치만 둔다. `main.css`만 전역 스타일이다.
  자식 컴포넌트 안쪽이나 `v-html`, CodeMirror처럼 템플릿 밖에서 만든 DOM을 꾸밀 때는 `:deep()`을 쓴다.
- 폭 900px 이하 배치는 각 컴포넌트의 `@media (max-width: 900px)`에 둔다.
- 변환 결과 HTML의 인라인 스타일(`StyleTheme`)과는 별개다.

## 이름

| 대상 | 규칙 | 예 |
|---|---|---|
| 컴포넌트 | PascalCase, 두 단어 이상 | `HtmlEditor`, `ImagePanel` |
| composable | `use` + 명사 | `useHtmlDraft` |
| 백엔드 호출 함수 | `fetch` + 대상 | `fetchConversion`, `fetchImageZip` |
| emit | 동사 원형, kebab-case | `submit`, `copy`, `insert` |
| CSS 클래스 | 컴포넌트 영역 이름을 앞에 붙인 kebab-case | `.image-chip`, `.doc-title` |

주석과 사용자 메시지는 한국어로 쓴다.

## 테스트

- 테스트는 `frontend/tests/<파일 이름>.test.ts`에 Vitest로 쓴다. 대상은 composable과 utils다.
- 컴포넌트 테스트는 두지 않는다(`vitest.config.ts`가 `environment: 'node'`). 그래서 컴포넌트에 로직을 남기면 테스트되지 않는 코드가 된다.
- 브라우저 API(`fetch`, `navigator.clipboard`, `localStorage`, `Image`)는 옵션으로 바꿔 넣어 테스트한다.
- 테스트 이름은 기대하는 동작을 한국어 문장으로 쓴다.

## 자동 검사 대응표

| 규칙 | 검사 |
|---|---|
| 코드 모양(들여쓰기, 따옴표, 속성 줄바꿈) | ESLint stylistic, 경고 0개 (`npm run lint`) |
| TypeScript strict, 템플릿 타입 | `npm run typecheck` |
| 컴포넌트와 `main.css` 클래스에 색, 모서리 값을 직접 쓰지 않음 | `tests/styleConventions.test.ts` |
| 컴포넌트 `<style>`은 `scoped` | `tests/styleConventions.test.ts` |
| 로직 위치, 옵션 객체, 구조 분해, `requestApi` 사용 | 자동 검사 없음. 이 문서와 리뷰로 지킨다 |
