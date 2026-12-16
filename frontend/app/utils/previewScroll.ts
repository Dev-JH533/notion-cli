interface Box {
  top: number
  bottom: number
}

/**
 * 미리보기 안의 요소가 보이도록 스크롤할 위치를 계산한다. 이미 보이면 null.
 * 보이지 않으면 요소가 미리보기 높이의 위쪽 1/3 지점에 오게 한다.
 *
 * @param target 요소의 화면 위치 (getBoundingClientRect)
 * @param container 미리보기 영역의 화면 위치
 * @param scrollTop 미리보기 영역의 현재 스크롤 위치
 */
export function scrollTopToReveal(target: Box, container: Box, scrollTop: number): number | null {
  if (target.top >= container.top && target.bottom <= container.bottom) return null
  const height = container.bottom - container.top
  return scrollTop + target.top - container.top - height / 3
}
