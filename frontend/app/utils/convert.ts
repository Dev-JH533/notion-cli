import type { ConvertResponse } from '../types/convert'
import { requestApi } from './request'

/** 노션 페이지 URL을 백엔드에 보내 변환 결과를 받는다. 백엔드 POST /api/convert와 맞춘다. */
export async function fetchConversion(pageUrl: string, fetchFn: typeof fetch = fetch): Promise<ConvertResponse> {
  const res = await requestApi('/api/convert', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ pageUrl }),
  }, '변환에 실패했습니다', fetchFn)
  return await res.json() as ConvertResponse
}
