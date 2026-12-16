/** 분할 창(편집기 | 미리보기)에서 왼쪽 창이 차지하는 비율 계산. */

export const DEFAULT_RATIO = 0.5

/** 양쪽 창이 모두 minPx 이상 남도록 비율을 제한한다. 너비가 모자라면 반반으로 둔다. */
export function clampRatio(ratio: number, width: number, minPx: number): number {
  if (!Number.isFinite(ratio)) return DEFAULT_RATIO
  if (width <= minPx * 2) return DEFAULT_RATIO
  const min = minPx / width
  return Math.min(1 - min, Math.max(min, ratio))
}

/** 마우스 x 좌표를 컨테이너 안의 비율로 바꾼다. */
export function ratioFromPointer(clientX: number, left: number, width: number, minPx: number): number {
  if (width <= 0) return DEFAULT_RATIO
  return clampRatio((clientX - left) / width, width, minPx)
}

/** 저장해 둔 값을 읽는다. 0과 1 사이 숫자가 아니면 기본값을 쓴다. */
export function parseStoredRatio(raw: string | null): number {
  if (raw === null) return DEFAULT_RATIO
  const n = Number(raw)
  return Number.isFinite(n) && n > 0 && n < 1 ? n : DEFAULT_RATIO
}
