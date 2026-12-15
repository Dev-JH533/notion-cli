#!/usr/bin/env bash
# Stop hook: Claude가 작업을 끝내려 할 때 scripts/verify.sh를 실행한다.
# - 마지막으로 통과한 뒤 파일이 바뀌지 않았으면 건너뛴다.
# - 실패하면 exit 2로 종료를 막고, 실패 내용을 Claude에게 돌려준다.
#   (연속 차단 횟수는 Claude Code가 제한하므로 무한 반복되지 않는다)
set -uo pipefail
ROOT="${CLAUDE_PROJECT_DIR:-$(cd "$(dirname "$0")/../.." && pwd)}"
STATE="$ROOT/.claude/hooks/.state"
mkdir -p "$STATE"
cat >/dev/null   # stdin(JSON)은 쓰지 않는다

cd "$ROOT" || exit 0
# .gitignore를 따르는 작업 트리 파일 내용의 지문
fingerprint=$(git ls-files -co --exclude-standard -z | xargs -0 sha1sum 2>/dev/null | sha1sum | cut -d' ' -f1)
if [[ -f "$STATE/last-verified" && "$(cat "$STATE/last-verified")" == "$fingerprint" ]]; then
  exit 0
fi

if output=$(scripts/verify.sh 2>&1); then
  echo "$fingerprint" > "$STATE/last-verified"
  exit 0
fi

{
  echo "scripts/verify.sh가 실패했습니다. 원인을 고친 뒤 다시 확인하세요."
  echo "golden 기대값 불일치라면 변경이 의도한 것인지 먼저 판단하세요. 검토 없이 -Pgolden.update=true로 덮지 마세요."
  echo "----- 출력 마지막 120줄 -----"
  echo "$output" | grep -v "Sharing is only supported" | tail -120
} >&2
exit 2
