/**
 * HTML 소스에서 태그마다 소스 안의 위치(start~end)를 찾는다.
 * 편집기 커서 위치를 미리보기의 요소와 연결하는 데 쓴다.
 *
 * 브라우저 파서를 쓰지 않는 이유: 브라우저는 <tbody>를 끼워 넣는 등 구조를 바꾸고 소스 위치를 알려 주지 않는다.
 * 대신 미리보기용 HTML(instrumented)의 각 시작 태그에 data-src="번호"를 넣어 두고 번호로 요소를 찾는다.
 */

export interface SourceElement {
  id: number
  tag: string
  /** 시작 태그의 '<' 위치 */
  start: number
  /** 닫는 태그의 '>' 다음 위치. 닫는 태그가 없으면 부모가 닫히는 위치나 문서 끝 */
  end: number
}

export interface SourceIndex {
  elements: SourceElement[]
  /** 각 시작 태그에 data-src="id"를 넣은 HTML. 미리보기에만 쓰고 복사하지 않는다 */
  instrumented: string
}

export const SOURCE_ATTR = 'data-src'

const VOID_TAGS = new Set(['area', 'base', 'br', 'col', 'embed', 'hr', 'img', 'input', 'link', 'meta', 'source', 'track', 'wbr'])
const RAW_TEXT_TAGS = new Set(['script', 'style', 'textarea', 'title'])
const TAG_OPEN = /^<(\/?)([a-zA-Z][a-zA-Z0-9-]*)/

/** pos부터 따옴표 안을 건너뛰며 태그를 닫는 '>'의 위치를 찾는다. 없으면 -1 */
function findTagEnd(html: string, pos: number): number {
  let quote: string | null = null
  for (let i = pos; i < html.length; i++) {
    const c = html[i]
    if (quote) {
      if (c === quote) quote = null
    }
    else if (c === '"' || c === '\'') {
      quote = c
    }
    else if (c === '>') {
      return i
    }
  }
  return -1
}

export function indexHtml(html: string): SourceIndex {
  const elements: SourceElement[] = []
  const stack: SourceElement[] = []
  const out: string[] = []
  let copied = 0
  let i = 0

  while (i < html.length) {
    const lt = html.indexOf('<', i)
    if (lt < 0) break
    if (html.startsWith('<!--', lt)) {
      const close = html.indexOf('-->', lt + 4)
      i = close < 0 ? html.length : close + 3
      continue
    }
    const m = TAG_OPEN.exec(html.slice(lt, lt + 64))
    if (!m) {
      i = lt + 1
      continue
    }
    const tagEnd = findTagEnd(html, lt + m[0].length)
    if (tagEnd < 0) break
    const tag = m[2]!.toLowerCase()

    if (m[1]) {
      // 닫는 태그: 같은 이름의 가장 가까운 열린 요소까지 닫는다 (사이에 안 닫힌 요소가 있으면 함께 닫힘)
      let idx = -1
      for (let s = stack.length - 1; s >= 0; s--) {
        if (stack[s]!.tag === tag) {
          idx = s
          break
        }
      }
      if (idx >= 0) {
        while (stack.length > idx) stack.pop()!.end = tagEnd + 1
      }
      i = tagEnd + 1
      continue
    }

    const el: SourceElement = { id: elements.length, tag, start: lt, end: tagEnd + 1 }
    elements.push(el)
    const insertAt = lt + m[0].length
    out.push(html.slice(copied, insertAt), ` ${SOURCE_ATTR}="${el.id}"`)
    copied = insertAt

    const selfClosing = html[tagEnd - 1] === '/'
    if (!VOID_TAGS.has(tag) && !selfClosing) {
      stack.push(el)
      if (RAW_TEXT_TAGS.has(tag)) {
        const close = html.toLowerCase().indexOf(`</${tag}`, tagEnd + 1)
        i = close < 0 ? html.length : close
        continue
      }
    }
    i = tagEnd + 1
  }

  for (const el of stack) el.end = html.length
  out.push(html.slice(copied))
  return { elements, instrumented: out.join('') }
}

/** 소스 범위 [from, to]를 감싸는 가장 안쪽 요소. 없으면 null */
export function findElementAt(index: SourceIndex, from: number, to: number = from): SourceElement | null {
  let best: SourceElement | null = null
  for (const el of index.elements) {
    if (el.start <= from && to <= el.end && (!best || el.end - el.start <= best.end - best.start)) {
      best = el
    }
  }
  return best
}

/**
 * 미리보기 요소의 data-src 값으로 소스에서 시작 태그 위치를 찾는다. 미리보기를 클릭해 편집기 커서를 옮기는 데 쓴다.
 * 값이 없거나 숫자가 아니거나 범위를 벗어나면 null
 */
export function sourceStartOf(index: SourceIndex, sourceId: string | null | undefined): number | null {
  if (!sourceId || !/^\d+$/.test(sourceId)) return null
  return index.elements[Number(sourceId)]?.start ?? null
}
