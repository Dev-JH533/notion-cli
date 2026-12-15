#!/usr/bin/env bash
# 변경 후 반드시 실행하는 검증. 모든 단계가 통과해야 작업 완료로 본다.
#   scripts/verify.sh          백엔드 포맷/테스트 + 프런트 린트/타입체크
#   scripts/verify.sh --full   위 항목 + 프런트 프로덕션 빌드
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

echo "== backend: ./gradlew check (포맷, 컴파일, 단위/golden/아키텍처/문서 일치 테스트)"
# 실패한 테스트 이름과 메시지가 보이도록 -q 없이 실행하고 진행 줄만 걸러낸다.
(cd "$ROOT/backend" && ./gradlew check --console=plain 2>&1 | grep -vE "^> Task |^$|Sharing is only supported|configuration cache|actionable tasks")

echo "== harness: hook 판정 테스트"
if ! hook_out=$(cd "$ROOT" && node --test .claude/hooks 2>&1); then
  echo "$hook_out" | grep -vE "^✔|^ℹ (cancelled|skipped|todo|duration)"
  exit 1
fi

echo "== frontend: eslint (경고 0개)"
(cd "$ROOT/frontend" && npm run --silent lint)

echo "== frontend: nuxt typecheck"
(cd "$ROOT/frontend" && npm run --silent typecheck)

echo "== frontend: vitest (프런트 로직)"
(cd "$ROOT/frontend" && npm run --silent test 2>&1 | grep -E "Test Files|Tests|FAIL|AssertionError|Expected|Received|✗|×" ; exit "${PIPESTATUS[0]}")

if [[ "${1:-}" == "--full" ]]; then
  echo "== frontend: nuxt build"
  (cd "$ROOT/frontend" && npm run --silent build >/dev/null)
fi

echo "verify: OK"
