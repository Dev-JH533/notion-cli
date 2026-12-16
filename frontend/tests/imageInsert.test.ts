import { describe, expect, it } from 'vitest'
import { extractTistoryImages, fitSize, imageLine, insertImages } from '../app/utils/imageInsert'
import type { ImageRef } from '../app/types/convert'

/** ImageRenderer 출력과 같은 모양의 박스 */
const box = (index: number, name = 'a.png') => {
  const nn = String(index).padStart(2, '0')
  return `<div style="border:2px dashed #E03E3E;"><p style="margin:0;">📷 [이미지 ${nn}] ${name}</p>`
    + `<p style="font-size:0.85em;">${name}을(를) 사진 버튼으로 올리세요. 이 문구를 지우고, 생긴 이미지 코드 줄을 &lt;p&gt;와 &lt;/p&gt;로 감싸 넣으세요.</p></div>`
}
const ref = (index: number, caption = ''): ImageRef => ({ index, fileName: `${index}.png`, url: `u${index}`, external: false, caption })
const token = (key: string) => `[##_Image|kage@${key}/img.png|alignCenter|width="100%"|_##]`

describe('extractTistoryImages', () => {
  it('한 줄에 붙어 있는 치환자도 나타난 순서대로 꺼낸다', () => {
    const html = `${token('a')}${token('b')}\n<p>본문</p>\n${token('c')}`
    expect(extractTistoryImages(html)).toEqual([
      { key: 'kage@a/img.png', align: 'alignCenter' },
      { key: 'kage@b/img.png', align: 'alignCenter' },
      { key: 'kage@c/img.png', align: 'alignCenter' },
    ])
  })

  it('치환자가 없으면 빈 목록', () => {
    expect(extractTistoryImages('<p>[이미지 01]</p>')).toEqual([])
  })
})

describe('fitSize', () => {
  it('최대 폭보다 크면 줄이고 비율대로 높이를 계산한다', () => {
    expect(fitSize({ width: 1400, height: 700 }, 700)).toEqual({ width: 700, height: 350 })
  })

  it('작은 이미지는 원본 크기를 쓴다', () => {
    expect(fitSize({ width: 300, height: 200 }, 700)).toEqual({ width: 300, height: 200 })
  })

  it('크기를 모르면 폭만 정한다', () => {
    expect(fitSize(undefined, 700)).toEqual({ width: 700 })
  })
})

describe('imageLine', () => {
  it('p로 감싸고 width, height 칸을 px로 쓴다', () => {
    expect(imageLine({ key: 'kage@a/img.png', align: 'alignCenter' }, { width: 700, height: 350 }, ''))
      .toBe('<p>[##_Image|kage@a/img.png|alignCenter|width="700"|height="350"|_##]</p>')
  })

  it('캡션의 칸 구분 문자와 HTML 특수 문자를 바꾼다', () => {
    expect(imageLine({ key: 'k', align: 'alignCenter' }, { width: 10 }, 'a|b <c>_##'))
      .toBe('<p>[##_Image|k|alignCenter|width="10"|a b &lt;c&gt;__##]</p>')
  })
})

describe('insertImages', () => {
  const sizes = new Map([[1, { width: 1400, height: 700 }], [2, { width: 300, height: 200 }]])

  it('줄을 나누고 들여쓴 박스(HtmlFormatter 출력)에도 넣는다', () => {
    const html = '<div style="a">\n  <div style="box">\n    <p>📷 [이미지 01] 1.png</p>\n    <p>안내</p>\n  </div>\n</div>\n'
    const result = insertImages(html, token('a'), [ref(1)], sizes, 700)
    expect(result.html).toBe('<div style="a">\n  <p>[##_Image|kage@a/img.png|alignCenter|width="700"|height="350"|_##]</p>\n</div>\n')
  })

  it('n번째 치환자를 n번 박스 자리에 넣는다', () => {
    const html = `<h2>제목</h2>\n${box(1)}\n<p>중간</p>\n${box(2)}\n`
    const result = insertImages(html, `${token('a')}${token('b')}`, [ref(1), ref(2, '그림 설명')], sizes, 700)
    expect(result.html).toBe('<h2>제목</h2>\n'
      + '<p>[##_Image|kage@a/img.png|alignCenter|width="700"|height="350"|_##]</p>\n<p>중간</p>\n'
      + '<p>[##_Image|kage@b/img.png|alignCenter|width="300"|height="200"|그림 설명_##]</p>\n')
    expect(result.inserted).toEqual([1, 2])
    expect(result.warnings).toEqual([])
  })

  it('편집기에서 박스 위치가 바뀌어도 번호로 찾는다', () => {
    const html = `${box(2)}\n${box(1)}`
    const result = insertImages(html, `${token('a')}${token('b')}`, [ref(2), ref(1)], sizes, 700)
    expect(result.html.indexOf('kage@b')).toBeLessThan(result.html.indexOf('kage@a'))
  })

  it('개수가 다르면 앞에서부터 넣고 알린다', () => {
    const result = insertImages(`${box(1)}${box(2)}`, token('a'), [ref(1), ref(2)], sizes, 700)
    expect(result.inserted).toEqual([1])
    expect(result.html).toContain('📷 [이미지 02]')
    expect(result.warnings[0]).toContain('올린 이미지는 1개, 박스는 2개')
  })

  it('지운 박스와 크기를 모르는 이미지를 알린다', () => {
    const result = insertImages(box(3), `${token('a')}${token('b')}`, [ref(1), ref(3)], new Map(), 640)
    expect(result.inserted).toEqual([3])
    expect(result.html).toBe('<p>[##_Image|kage@b/img.png|alignCenter|width="640"|_##]</p>')
    expect(result.warnings).toEqual([
      '편집기에서 박스를 찾지 못해 넣지 못한 이미지: 1번',
      '원본 크기를 몰라 폭만 640px로 넣은 이미지: 3번. Tistory 미리보기에서 확인하세요.',
    ])
  })

  it('치환자가 없으면 그대로 둔다', () => {
    const result = insertImages(box(1), '<p>본문</p>', [ref(1)], sizes, 700)
    expect(result.html).toBe(box(1))
    expect(result.inserted).toEqual([])
    expect(result.warnings).toHaveLength(1)
  })
})
