import { readdirSync, readFileSync } from 'node:fs'
import { join, relative } from 'node:path'
import { fileURLToPath } from 'node:url'
import { describe, expect, it } from 'vitest'

/**
 * 화면 스타일 규칙(docs/frontend-conventions.md "스타일")을 검사한다.
 * - 색, 모서리, 그림자 값은 main.css의 :root 변수로만 정하고, 나머지 곳은 var(--...)만 쓴다.
 * - 컴포넌트의 <style>은 scoped로 쓴다.
 */

const APP = fileURLToPath(new URL('../app', import.meta.url))
const MAIN_CSS = join(APP, 'assets/css/main.css')

const COLOR_LITERAL = /#[0-9a-f]{3,8}\b|\b(?:rgba?|hsla?)\(|\b(?:white|black)\b/i
const VAR_ONLY = /^var\(--[a-z0-9-]+\)$/
const RADIUS = /^border(?:-[a-z]+)*-radius$/

function vueFiles(dir: string): string[] {
  return readdirSync(dir, { withFileTypes: true }).flatMap((e) => {
    const path = join(dir, e.name)
    if (e.isDirectory()) return vueFiles(path)
    return e.name.endsWith('.vue') ? [path] : []
  })
}

/** CSS에서 규칙 본문의 "속성: 값" 목록을 꺼낸다. */
function declarations(css: string): { prop: string, value: string }[] {
  const body = css.replace(/\/\*[\s\S]*?\*\//g, '')
  const out: { prop: string, value: string }[] = []
  for (const block of body.matchAll(/\{([^{}]*)\}/g)) {
    for (const decl of block[1]!.split(';')) {
      const i = decl.indexOf(':')
      if (i > 0) out.push({ prop: decl.slice(0, i).trim().toLowerCase(), value: decl.slice(i + 1).trim() })
    }
  }
  return out
}

/** 규칙을 어긴 선언을 "파일: 속성: 값"으로 돌려준다. */
function violations(file: string, css: string): string[] {
  const name = relative(APP, file).replaceAll('\\', '/')
  return declarations(css).flatMap(({ prop, value }) => {
    const literal = COLOR_LITERAL.test(value)
      || (RADIUS.test(prop) && !VAR_ONLY.test(value))
      || (prop === 'box-shadow' && value !== 'none' && !VAR_ONLY.test(value))
    return literal ? [`${name}: ${prop}: ${value}`] : []
  })
}

function styleBlocks(source: string): { attrs: string, css: string }[] {
  return [...source.matchAll(/<style([^>]*)>([\s\S]*?)<\/style>/g)].map(m => ({ attrs: m[1]!, css: m[2]! }))
}

describe('화면 스타일 규칙', () => {
  const files = vueFiles(APP)

  it('컴포넌트는 색, 모서리, 그림자 값을 직접 쓰지 않고 main.css 변수를 쓴다', () => {
    const found = files.flatMap(f => styleBlocks(readFileSync(f, 'utf8')).flatMap(b => violations(f, b.css)))
    expect(found, '새 값이 필요하면 main.css :root에 변수를 먼저 추가하세요').toEqual([])
  })

  it('main.css의 클래스도 :root 변수만 쓴다', () => {
    const css = readFileSync(MAIN_CSS, 'utf8').replace(/:root\s*\{[^}]*\}/, '')
    expect(violations(MAIN_CSS, css)).toEqual([])
  })

  it('컴포넌트의 <style>은 scoped다', () => {
    const unscoped = files
      .filter(f => styleBlocks(readFileSync(f, 'utf8')).some(b => !/\bscoped\b/.test(b.attrs)))
      .map(f => relative(APP, f).replaceAll('\\', '/'))
    expect(unscoped, '전역 스타일은 main.css에만 둡니다').toEqual([])
  })
})
