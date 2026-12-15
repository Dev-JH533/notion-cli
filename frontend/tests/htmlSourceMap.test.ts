import { describe, expect, it } from 'vitest'
import { findElementAt, indexHtml } from '../app/utils/htmlSourceMap'

/** 소스에서 needle이 처음 나오는 위치 (+ offset) */
const at = (html: string, needle: string, offset = 0) => html.indexOf(needle) + offset

describe('indexHtml', () => {
  it('중첩된 요소의 소스 범위를 찾는다', () => {
    const html = '<p>a <strong>b</strong></p>\n<hr>'
    const { elements } = indexHtml(html)
    expect(elements.map(e => [e.tag, html.slice(e.start, e.end)])).toEqual([
      ['p', '<p>a <strong>b</strong></p>'],
      ['strong', '<strong>b</strong>'],
      ['hr', '<hr>'],
    ])
  })

  it('미리보기용 HTML의 시작 태그에만 번호를 넣는다', () => {
    const { instrumented } = indexHtml('<p style="x">a<br></p>')
    expect(instrumented).toBe('<p data-src="0" style="x">a<br data-src="1"></p>')
  })

  it('속성값 안의 > 와 주석은 태그로 보지 않는다', () => {
    const html = '<a href="x?a>b" title=\'c>d\'>링크</a><!-- <p>주석</p> --><p>끝</p>'
    const { elements } = indexHtml(html)
    expect(elements.map(e => e.tag)).toEqual(['a', 'p'])
    expect(html.slice(elements[0]!.start, elements[0]!.end)).toBe('<a href="x?a>b" title=\'c>d\'>링크</a>')
  })

  it('닫히지 않은 요소는 부모가 닫힐 때 함께 닫힌다', () => {
    const html = '<ul><li>하나<li>둘</ul><p>다음</p>'
    const { elements } = indexHtml(html)
    const li2 = elements[2]!
    expect(li2.tag).toBe('li')
    expect(li2.end).toBe(at(html, '</ul>', 5))
  })

  it('끝까지 닫히지 않은 요소는 문서 끝까지로 본다', () => {
    const html = '<div><p>미완성'
    expect(indexHtml(html).elements.every(e => e.end === html.length)).toBe(true)
  })

  it('편집 중 깨진 태그가 있어도 멈추지 않는다', () => {
    expect(() => indexHtml('<p>a</p><di')).not.toThrow()
    expect(() => indexHtml('< p>a</p></없음>')).not.toThrow()
  })
})

describe('findElementAt', () => {
  const html = '<h3>제목</h3>\n<table><tr><td>칸 <code>x</code></td></tr></table>'
  const index = indexHtml(html)

  it('커서를 감싸는 가장 안쪽 요소를 고른다', () => {
    expect(findElementAt(index, at(html, 'x'))?.tag).toBe('code')
    expect(findElementAt(index, at(html, '칸'))?.tag).toBe('td')
    expect(findElementAt(index, at(html, '제목'))?.tag).toBe('h3')
  })

  it('시작 태그의 속성 위에 커서가 있어도 그 요소다', () => {
    expect(findElementAt(index, at(html, '<table', 3))?.tag).toBe('table')
  })

  it('여러 요소에 걸친 선택은 둘 다 감싸는 요소를 고른다', () => {
    expect(findElementAt(index, at(html, '칸'), at(html, 'x'))?.tag).toBe('td')
    expect(findElementAt(index, at(html, '제목'), at(html, '칸'))).toBeNull()
  })

  it('닫는 태그 바로 뒤(줄 끝)는 그 요소로 본다', () => {
    expect(findElementAt(index, at(html, '\n'))?.tag).toBe('h3')
    expect(findElementAt(index, at(html, '\n', 1))?.tag).toBe('table')
  })

  it('어떤 요소에도 속하지 않는 빈 줄이면 null', () => {
    const blank = '<p>a</p>\n\n<p>b</p>'
    expect(findElementAt(indexHtml(blank), at(blank, '\n', 1))).toBeNull()
  })
})
