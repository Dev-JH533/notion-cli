# 0004. 코드 구문 색상은 직접 만든 토큰 분리기 + 인라인 색

- 상태: 확정 (2026-12-15)

노션 코드 블록처럼 키워드, 문자열, 주석, 숫자에 색을 입힌다. 색은 노션과 같은 Prism 기본 테마 값이다.

- Prism, highlight.js는 class를 붙이고 CSS로 색을 칠한다. Tistory 스킨에 그 CSS가 없으므로 쓰지 않는다 (decisions/0002).
- 색은 토큰마다 `<span style="color:...">`로 넣는다. 코드 HTML이 커지고, HTML 편집기에서 코드 내용을 고치기가 불편해지는 것은 감수한다.
- `convert.highlight`에 언어별 규칙(키워드, 주석, 따옴표)만 두는 단순한 토큰 분리기를 만든다. 외부 라이브러리 없이 순수 Java로 두어 golden 테스트로 검증한다.
- 지원 언어: Java, JavaScript/TypeScript, JSON, Python, SQL, Bash(shell). 그 밖의 언어는 색 없이 출력한다.
- 한계: 문법 분석기가 아니라서 문자열 보간(`${}`), 정규식 리터럴, 셸 heredoc 같은 경우는 틀리게 칠할 수 있다.
