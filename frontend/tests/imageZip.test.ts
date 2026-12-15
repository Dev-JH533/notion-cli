import { describe, expect, it } from 'vitest'
import { fetchImageZip, MISSING_HEADER, zipFileName, zipUrl } from '../app/utils/imageZip'

describe('zipUrl', () => {
  it('페이지 ID로 zip 경로를 만든다', () => {
    expect(zipUrl('abc-123')).toBe('/api/pages/abc-123/images.zip')
  })
})

describe('zipFileName', () => {
  it('제목의 금지 문자와 공백을 _로 바꾼다', () => {
    expect(zipFileName('Spring: 정리 / 1편?')).toBe('Spring_정리_1편_images.zip')
  })

  it('제목이 비면 기본 이름을 쓴다', () => {
    expect(zipFileName('')).toBe('images.zip')
    expect(zipFileName('  ')).toBe('images.zip')
  })
})

describe('fetchImageZip', () => {
  const fetchReturning = (res: Response) => (async () => res) as typeof fetch

  it('zip 내용과 누락 수를 돌려준다', async () => {
    const res = new Response(new Uint8Array([80, 75]), { headers: { [MISSING_HEADER]: '2' } })
    const zip = await fetchImageZip('/x', fetchReturning(res))
    expect(zip.missing).toBe(2)
    expect(new Uint8Array(await zip.blob.arrayBuffer())).toEqual(new Uint8Array([80, 75]))
  })

  it('누락 헤더가 없으면 0으로 본다', async () => {
    const zip = await fetchImageZip('/x', fetchReturning(new Response('PK')))
    expect(zip.missing).toBe(0)
  })

  it('오류 응답이면 ProblemDetail의 detail을 메시지로 던진다', async () => {
    const res = new Response(JSON.stringify({ detail: '이 페이지에는 이미지가 없습니다.' }), { status: 404 })
    await expect(fetchImageZip('/x', fetchReturning(res))).rejects.toThrow('이 페이지에는 이미지가 없습니다.')
  })

  it('detail이 없으면 상태 코드를 알린다', async () => {
    const res = new Response('oops', { status: 502 })
    await expect(fetchImageZip('/x', fetchReturning(res))).rejects.toThrow('HTTP 502')
  })

  it('연결이 안 되면 백엔드 실행 여부를 안내한다', async () => {
    const failing = (async () => {
      throw new TypeError('fetch failed')
    }) as typeof fetch
    await expect(fetchImageZip('/x', failing)).rejects.toThrow('백엔드가 실행 중인지')
  })
})
