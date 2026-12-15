// node --test .claude/hooks  (scripts/verify.sh가 실행한다)
const { test } = require('node:test')
const assert = require('node:assert')
const { check } = require('./guard-secrets.js')

const denied = [
  'cat .env',
  'cat ../.env',
  'type .env.local',
  'Get-Content .env',
  'echo $NOTION_TOKEN',
  'echo ${NOTION_TOKEN}',
  'echo $env:NOTION_TOKEN',
  'printenv NOTION_TOKEN',
  'cat <<\'EOF\' > x.md\nhello\nEOF\ncat .env',
]

const allowed = [
  'cat .env.example',
  './gradlew bootRun',
  'ls frontend/.nuxt',
  'grep -r environment .',
  'NOTION_TOKEN= curl x',
  'cat > CLAUDE.md <<\'EOF\'\n`.env`는 읽지 않는다. cat .env 금지\nEOF',
  'cat > a.md <<EOF\n$NOTION_TOKEN 설명\nEOF\necho done',
]

for (const command of denied) {
  test(`deny: ${command.replace(/\n/g, '⏎')}`, () => assert.ok(check(command)))
}

for (const command of allowed) {
  test(`allow: ${command.replace(/\n/g, '⏎')}`, () => assert.strictEqual(check(command), null))
}
