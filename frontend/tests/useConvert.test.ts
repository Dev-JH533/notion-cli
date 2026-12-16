import { describe, expect, it } from 'vitest'
import { useConvert } from '../app/composables/useConvert'
import type { ConvertResponse } from '../app/types/convert'

const response: ConvertResponse = { pageId: 'p', title: 't', html: '<p>a</p>', images: [], warnings: [] }

describe('useConvert', () => {
  it('성공하면 결과를 저장하고 돌려준다', async () => {
    const c = useConvert({ fetchConversion: async () => response })
    const pending = c.convert('u')
    expect(c.loading.value).toBe(true)
    expect(await pending).toEqual(response)
    expect(c.result.value).toEqual(response)
    expect(c.loading.value).toBe(false)
    expect(c.error.value).toBe('')
  })

  it('실패하면 null을 돌려주고 이전 결과는 남긴다', async () => {
    let fail = false
    const c = useConvert({
      fetchConversion: async () => {
        if (fail) throw new Error('페이지를 찾지 못했습니다.')
        return response
      },
    })
    await c.convert('u')
    fail = true
    expect(await c.convert('u')).toBeNull()
    expect(c.error.value).toBe('페이지를 찾지 못했습니다.')
    expect(c.result.value).toEqual(response)
    expect(c.loading.value).toBe(false)
  })
})
