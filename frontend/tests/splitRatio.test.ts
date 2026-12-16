import { describe, expect, it } from 'vitest'
import { clampRatio, DEFAULT_RATIO, parseStoredRatio, ratioFromPointer } from '../app/utils/splitRatio'

describe('clampRatio', () => {
  it('범위 안의 값은 그대로 둔다', () => {
    expect(clampRatio(0.3, 1000, 200)).toBe(0.3)
  })

  it('양쪽 창이 최소 너비보다 좁아지지 않게 한다', () => {
    expect(clampRatio(0.05, 1000, 200)).toBe(0.2)
    expect(clampRatio(0.95, 1000, 200)).toBe(0.8)
  })

  it('컨테이너가 최소 너비 두 배보다 좁으면 반반으로 둔다', () => {
    expect(clampRatio(0.3, 300, 200)).toBe(DEFAULT_RATIO)
  })

  it('숫자가 아니면 기본값을 쓴다', () => {
    expect(clampRatio(Number.NaN, 1000, 200)).toBe(DEFAULT_RATIO)
  })
})

describe('ratioFromPointer', () => {
  it('컨테이너 왼쪽 기준 위치를 비율로 바꾼다', () => {
    expect(ratioFromPointer(400, 100, 1000, 200)).toBe(0.3)
  })

  it('컨테이너 밖으로 끌어도 최소 너비에서 멈춘다', () => {
    expect(ratioFromPointer(0, 100, 1000, 200)).toBe(0.2)
    expect(ratioFromPointer(5000, 100, 1000, 200)).toBe(0.8)
  })

  it('너비가 0이면 기본값을 쓴다', () => {
    expect(ratioFromPointer(10, 0, 0, 200)).toBe(DEFAULT_RATIO)
  })
})

describe('parseStoredRatio', () => {
  it('0과 1 사이 숫자만 받는다', () => {
    expect(parseStoredRatio('0.62')).toBe(0.62)
    expect(parseStoredRatio(null)).toBe(DEFAULT_RATIO)
    expect(parseStoredRatio('abc')).toBe(DEFAULT_RATIO)
    expect(parseStoredRatio('0')).toBe(DEFAULT_RATIO)
    expect(parseStoredRatio('1.5')).toBe(DEFAULT_RATIO)
  })
})
