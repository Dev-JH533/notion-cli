import { describe, expect, it, vi } from 'vitest'
import { requestApi } from '../app/utils/request'
import { fetchConversion } from '../app/utils/convert'

const fetchReturning = (res: Response) => (async () => res) as typeof fetch

describe('requestApi', () => {
  it('성공 응답을 그대로 돌려준다', async () => {
    const res = await requestApi('/x', {}, '실패', fetchReturning(new Response('ok')))
    expect(await res.text()).toBe('ok')
  })

  it('오류 응답이면 ProblemDetail의 detail을 메시지로 던진다', async () => {
    const res = new Response(JSON.stringify({ status: 400, detail: 'URL에서 노션 페이지 ID를 찾지 못했습니다' }), { status: 400 })
    await expect(requestApi('/x', {}, '실패', fetchReturning(res))).rejects.toThrow('URL에서 노션 페이지 ID를 찾지 못했습니다')
  })

  it('detail이 없으면 실패 문장과 상태 코드를 알린다', async () => {
    const res = new Response('oops', { status: 500 })
    await expect(requestApi('/x', {}, '변환에 실패했습니다', fetchReturning(res))).rejects.toThrow('변환에 실패했습니다 (HTTP 500).')
  })

  it('연결이 안 되면 백엔드 실행 여부를 안내한다', async () => {
    const failing = (async () => {
      throw new TypeError('fetch failed')
    }) as typeof fetch
    await expect(requestApi('/x', {}, '변환에 실패했습니다', failing)).rejects.toThrow('변환에 실패했습니다. 백엔드가 실행 중인지 확인하세요.')
  })
})

describe('fetchConversion', () => {
  it('페이지 URL을 JSON 본문으로 POST한다', async () => {
    const body = { pageId: 'p', title: 't', html: '<p>a</p>', images: [], warnings: [] }
    const fetchFn = vi.fn(async () => new Response(JSON.stringify(body)))
    const result = await fetchConversion('https://notion.so/x', fetchFn as unknown as typeof fetch)
    expect(result).toEqual(body)
    expect(fetchFn).toHaveBeenCalledWith('/api/convert', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ pageUrl: 'https://notion.so/x' }),
    }))
  })
})
