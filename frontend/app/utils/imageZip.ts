/** 백엔드 ConvertController.MISSING_HEADER와 맞춘다. */
export const MISSING_HEADER = 'X-Missing-Images'

export interface ImageZip {
  blob: Blob
  /** zip에 넣지 못한 이미지 수 */
  missing: number
}

export function zipUrl(pageId: string): string {
  return `/api/pages/${encodeURIComponent(pageId)}/images.zip`
}

/** 페이지 제목으로 zip 파일 이름을 만든다. 파일 이름에 쓸 수 없는 문자와 공백은 _로 바꾼다. */
export function zipFileName(title: string): string {
  const name = title.replace(/[\\/:*?"<>|\s]+/g, '_').replace(/^_+|_+$/g, '')
  return name ? `${name}_images.zip` : 'images.zip'
}

/** zip을 받는다. 실패하면 백엔드 ProblemDetail의 detail을 메시지로 던진다. */
export async function fetchImageZip(url: string, fetchFn: typeof fetch = fetch): Promise<ImageZip> {
  let res: Response
  try {
    res = await fetchFn(url)
  }
  catch {
    throw new Error('zip을 받지 못했습니다. 백엔드가 실행 중인지 확인하세요.')
  }
  if (!res.ok) {
    const body = await res.json().catch(() => null) as { detail?: string } | null
    throw new Error(body?.detail ?? `zip을 받지 못했습니다 (HTTP ${res.status}).`)
  }
  return { blob: await res.blob(), missing: Number(res.headers.get(MISSING_HEADER) ?? 0) || 0 }
}

/** 브라우저 다운로드로 저장한다. */
export function saveBlob(blob: Blob, fileName: string): void {
  const href = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = href
  a.download = fileName
  a.click()
  URL.revokeObjectURL(href)
}
