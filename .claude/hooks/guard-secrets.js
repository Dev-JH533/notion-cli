// PreToolUse hook (Bash, PowerShell): 셸 명령으로 .env 파일이나 NOTION_TOKEN 값을 읽는 것을 막는다.
// Read/Edit 도구의 .env 접근은 .claude/settings.json의 permissions.deny가 막는다.
//
// heredoc 본문(<<'EOF' ... EOF)은 파일에 쓰는 글이라 검사에서 뺀다. 문서에 ".env"라는 글자가
// 들어 있다는 이유로 문서 작성이 막히지 않게 하려는 것이다.

/** heredoc 본문을 지운 명령 문자열 */
function stripHeredocs(command) {
  return command.replace(/<<-?\s*(['"]?)(\w+)\1[^\n]*\n[\s\S]*?\n\s*\2\s*(?=\n|$)/g, '<<heredoc')
}

const RULES = [
  [/(^|[^\w.-])\.env(?![\w.-])/, '.env 파일'],
  [/\.env\.(?!example\b)[\w-]+/, '.env.* 파일'],
  [/\$\{?NOTION_TOKEN\b|\$env:NOTION_TOKEN\b|printenv\s+NOTION_TOKEN/i, 'NOTION_TOKEN 값'],
]

function check(command) {
  const target = stripHeredocs(command)
  const hit = RULES.find(([re]) => re.test(target))
  return hit ? hit[1] : null
}

module.exports = { check, stripHeredocs }

if (require.main === module) {
  let input = ''
  process.stdin.on('data', c => (input += c)).on('end', () => {
    let command = ''
    try {
      command = JSON.parse(input).tool_input?.command ?? ''
    }
    catch {
      process.exit(0)
    }
    const what = check(command)
    if (!what) process.exit(0)
    process.stdout.write(JSON.stringify({
      hookSpecificOutput: {
        hookEventName: 'PreToolUse',
        permissionDecision: 'deny',
        permissionDecisionReason: `${what}에 접근하는 명령은 막혀 있습니다. 토큰이 대화 기록에 남지 않게 하려는 규칙입니다(CLAUDE.md 비밀값 항목). 토큰이 필요한 작업은 사용자에게 실행을 요청하세요. 문서에 이 이름을 써야 하면 heredoc이나 파일 편집 도구를 쓰세요.`,
      },
    }))
  })
}
