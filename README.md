# notion-cli

노션 페이지를 Tistory HTML 모드용 HTML로 변환하는 개인용 도구.

## 실행

1. `.env.example`을 `.env`로 복사하고 `NOTION_TOKEN`을 채운다.
2. 변환할 노션 페이지를 integration에 공유한다 (페이지 `…` 메뉴 → 연결).
3. `cd backend && ./gradlew bootRun`
4. `cd frontend && npm run dev` → http://localhost:3000

개발 규칙과 명령은 `CLAUDE.md`를 본다.
