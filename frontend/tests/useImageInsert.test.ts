import { describe, expect, it } from 'vitest'
import { useImageInsert } from '../app/composables/useImageInsert'
import type { ImageRef } from '../app/types/convert'

const ref = (index: number): ImageRef => ({ index, fileName: `${index}.png`, url: `u${index}`, external: false, caption: '' })
const box = '<div><p>📷 [이미지 01] 1.png</p></div>'
const token = '[##_Image|kage@a/img.png|alignCenter|width="100%"|_##]'

describe('useImageInsert', () => {
  it('읽지 못한 크기는 빼고 저장한다', async () => {
    const insert = useImageInsert({
      loadSize: async (url) => {
        if (url === 'u2') throw new Error('만료')
        return { width: 800, height: 400 }
      },
    })
    await insert.measure([ref(1), ref(2)])
    expect([...insert.sizes.value.keys()]).toEqual([1])
  })

  it('늦게 끝난 이전 측정 결과는 버린다', async () => {
    let release: () => void = () => {}
    const insert = useImageInsert({
      loadSize: url => url === 'u1'
        ? new Promise(resolve => (release = () => resolve({ width: 1, height: 1 })))
        : Promise.resolve({ width: 2, height: 2 }),
    })
    const first = insert.measure([ref(1)])
    await insert.measure([ref(2)])
    release()
    await first
    expect([...insert.sizes.value.keys()]).toEqual([2])
  })

  it('넣은 결과를 돌려주고 입력칸을 비운다', async () => {
    const insert = useImageInsert({ loadSize: async () => ({ width: 1400, height: 700 }) })
    await insert.measure([ref(1)])
    insert.source.value = token
    const html = insert.apply(box, [ref(1)])
    expect(html).toBe('<p>[##_Image|kage@a/img.png|alignCenter|width="700"|height="350"|_##]</p>')
    expect(insert.source.value).toBe('')
    expect(insert.message.value).toContain('1개')
  })

  it('최대 폭이 올바르지 않으면 기본값을 쓴다', async () => {
    const insert = useImageInsert({ loadSize: async () => ({ width: 1400, height: 700 }) })
    await insert.measure([ref(1)])
    insert.source.value = token
    insert.maxWidth.value = Number.NaN
    expect(insert.apply(box, [ref(1)])).toContain('width="700"')
  })

  it('하나도 넣지 못하면 null을 돌려주고 입력은 남긴다', () => {
    const insert = useImageInsert()
    insert.source.value = '<p>없음</p>'
    expect(insert.apply(box, [ref(1)])).toBeNull()
    expect(insert.source.value).toBe('<p>없음</p>')
    expect(insert.warnings.value).toHaveLength(1)
  })
})
