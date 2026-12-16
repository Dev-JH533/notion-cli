import { describe, expect, it } from 'vitest'
import { scrollTopToReveal } from '../app/utils/previewScroll'

describe('scrollTopToReveal', () => {
  const container = { top: 100, bottom: 400 }

  it('이미 보이면 스크롤하지 않는다', () => {
    expect(scrollTopToReveal({ top: 150, bottom: 200 }, container, 0)).toBeNull()
  })

  it('아래에 가려져 있으면 위쪽 1/3 지점에 오게 한다', () => {
    // 높이 300의 1/3 = 100. 요소 top(600) - 컨테이너 top(100) - 100 = 400
    expect(scrollTopToReveal({ top: 600, bottom: 650 }, container, 50)).toBe(450)
  })

  it('위로 지나가 있어도 같은 기준으로 맞춘다', () => {
    expect(scrollTopToReveal({ top: 50, bottom: 120 }, container, 500)).toBe(350)
  })
})
