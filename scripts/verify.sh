#!/usr/bin/env bash
# 변경 후 반드시 실행하는 검증. 모든 단계가 통과해야 작업 완료로 본다.
#   scripts/verify.sh          백엔드 테스트 + 프런트 타입체크
#   scripts/verify.sh --full   위 항목 + 프런트 프로덕션 빌드
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

echo "== backend: ./gradlew check (컴파일, 단위/golden/아키텍처 테스트)"
(cd "$ROOT/backend" && ./gradlew check -q)

echo "== frontend: nuxt typecheck"
(cd "$ROOT/frontend" && npm run --silent typecheck)

if [[ "${1:-}" == "--full" ]]; then
  echo "== frontend: nuxt build"
  (cd "$ROOT/frontend" && npm run --silent build >/dev/null)
fi

echo "verify: OK"
