# 커밋 메시지 규칙

[Conventional Commits 1.0.0](https://www.conventionalcommits.org/ko/v1.0.0/)을 따른다.
type 목록은 Angular 팀 규칙에서 온 것으로, commitlint의 `config-conventional`과 같다.

## 형식

```
<type>(<scope>): <제목>

<본문>

<꼬리말>
```

- 첫 줄(헤더)만 필수다. 본문과 꼬리말은 필요할 때 쓰고, 각각 앞에 빈 줄을 둔다.
- `type`과 `scope`는 영어 소문자, 제목과 본문은 한국어로 쓴다.

## type

| type | 쓰는 경우 | 예 |
|---|---|---|
| `feat` | 사용자가 쓸 수 있는 기능 추가나 변경 | 새 블록 변환, 편집기 기능 |
| `fix` | 버그 수정 | 잘못된 HTML 출력, 잘못된 옵션 처리 |
| `docs` | 문서만 변경 | `docs/`, `README.md`, `CLAUDE.md` |
| `style` | 동작이 바뀌지 않는 코드 모양 변경 | 포맷터 적용, 공백, 세미콜론 |
| `refactor` | 동작이 바뀌지 않는 구조 변경 | 클래스 분리, 이름 변경 |
| `perf` | 성능 개선 | 조회 횟수 줄이기 |
| `test` | 테스트만 추가하거나 수정 | golden 케이스 추가, 단위 테스트 |
| `build` | 빌드 설정, 의존성 변경 | `build.gradle.kts`, `package.json` |
| `ci` | CI 설정 변경 | GitHub Actions |
| `chore` | 위에 해당하지 않는 잡일 | `.gitignore`, 하네스 설정(`.claude/`, `scripts/`) |
| `revert` | 이전 커밋 되돌리기 | `revert: feat(convert): ...` |

어디에 넣을지 애매하면 사용자가 느끼는 변화를 기준으로 고른다.
기능이 바뀌면 `feat`, 고장이 고쳐지면 `fix`, 그 밖에는 나머지 type이다.

## scope

이 프로젝트에서 쓰는 범위. 하나의 커밋이 여러 범위에 걸치면 가장 중요한 범위를 쓰거나 생략한다.

| scope | 대상 |
|---|---|
| `convert` | `backend/.../convert` — 블록 → HTML 변환 규칙 |
| `notion` | `backend/.../notion` — Notion API 조회 |
| `api` | `backend/.../api`, `app` — REST API |
| `devtools` | `backend/.../devtools` — fixture 저장 도구 |
| `editor` | `frontend` — HTML 편집기, 미리보기 |
| `frontend` | `frontend` — 편집기 외 화면 |
| `harness` | `CLAUDE.md`, `.claude/`, `scripts/verify.sh`, 아키텍처/문서 일치 테스트 |
| `deps` | 의존성 버전 변경 (`build(deps): ...`) |

## 제목

- 50자 안팎으로, 무엇을 바꿨는지 쓴다. "~ 추가", "~ 수정", "~ 지원"처럼 명사형으로 끝낸다.
- 끝에 마침표를 찍지 않는다.
- 파일 이름보다 바뀐 동작을 쓴다.

## 본문

- **왜** 바꿨는지와 **무엇이 달라지는지**를 쓴다. 어떻게 바꿨는지는 코드에 있다.
- 한 줄은 72자 안팎에서 줄을 바꾼다.
- golden 기대값이 바뀌었으면 어떤 출력이 어떻게 바뀌었는지 요약한다.

## 꼬리말

- **호환이 깨지는 변경**: type 뒤에 `!`를 붙이고 꼬리말에 `BREAKING CHANGE: <설명>`을 쓴다.
  예: API 응답 필드 이름 변경, 변환 HTML 구조를 크게 바꿔서 기존 Tistory 글과 모양이 달라지는 경우.
- **이슈 연결**: `Refs: #12`, 이슈를 닫으면 `Closes: #12`.
- **Claude가 작성한 커밋**: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`를 마지막 줄에 넣는다.

## 커밋 단위

- 한 커밋에는 한 가지 목적만 담는다. 기능 추가와 관계없는 리팩터링은 따로 커밋한다.
- 커밋마다 `scripts/verify.sh`가 통과해야 한다.
- 변환 규칙을 바꿀 때는 golden 케이스, 구현, `block-mapping.md` 갱신을 한 커밋에 함께 담는다.
  `DocsConsistencyTest` 때문에 셋을 나누면 중간 커밋의 검증이 실패한다.

## 예

```
feat(convert): callout 블록 변환 지원

아이콘과 배경색을 인라인 스타일로 넣은 div로 변환한다.
노션 색상 이름은 StyleTheme의 배경색 표를 그대로 쓴다.

golden: callout 케이스 추가 (아이콘 있음/없음, 하위 블록 포함)
```

```
fix(devtools): -Pname 대신 -Pcase로 케이스 이름 받기

Gradle 프로젝트의 name 속성과 이름이 겹쳐서 입력값이 무시되고
항상 "backend"가 케이스 이름으로 쓰였다.
```

```
feat(api)!: 변환 응답의 images를 imageRefs로 변경

BREAKING CHANGE: 프런트엔드는 response.imageRefs를 읽어야 한다.
```

```
docs: Tistory 호환성 확인 결과 기록
test(convert): 중첩 목록 golden 케이스 추가
build(deps): codemirror 6.0.2로 올림
chore(harness): Stop hook 출력 줄 수를 120줄로 늘림
```

## 이 규칙 이전의 커밋

규칙을 정하기 전에 만든 커밋은 기록을 다시 써서 이 형식으로 바꿨다. 지금 `main`의 커밋은 모두 이 규칙을 따른다.
다시 쓰기 전의 기록은 로컬 `backup/before-rewrite` 브랜치에 남아 있다.
