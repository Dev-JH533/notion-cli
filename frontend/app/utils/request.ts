import type { ProblemDetail } from '../types/convert'

/**
 * 백엔드를 호출한다. 모든 백엔드 호출은 이 함수를 거친다(docs/frontend-conventions.md).
 * 연결이 안 되거나 오류 응답이면 사용자에게 보여 줄 문장으로 Error를 던진다.
 *
 * @param failMessage 실패했을 때 앞에 쓸 문장. 예: '변환에 실패했습니다'
 */
export async function requestApi(
  url: string,
  init: RequestInit,
  failMessage: string,
  fetchFn: typeof fetch = fetch,
): Promise<Response> {
  let res: Response
  try {
    res = await fetchFn(url, init)
  }
  catch {
    throw new Error(`${failMessage}. 백엔드가 실행 중인지 확인하세요.`)
  }
  if (!res.ok) {
    const body = await res.json().catch(() => null) as ProblemDetail | null
    throw new Error(body?.detail ?? `${failMessage} (HTTP ${res.status}).`)
  }
  return res
}
