import { onScopeDispose } from 'vue'

type LeaveTarget = Pick<Window, 'addEventListener' | 'removeEventListener'>

interface Options {
  /** 테스트용: beforeunload를 받을 대상을 바꿔 넣는다. 기본은 window, 없으면 아무것도 하지 않는다. */
  target?: LeaveTarget | null
}

/**
 * 저장하지 않은 수정이 있을 때 탭을 닫거나 새로고침하면 브라우저 확인 창을 띄운다.
 * 수정본은 저장하지 않으므로(docs/architecture.md) 실수로 잃지 않게 한다.
 */
export function useLeaveGuard(isDirty: () => boolean, options: Options = {}) {
  const { target = typeof window === 'undefined' ? null : window } = options

  function onBeforeUnload(event: Event) {
    if (isDirty()) event.preventDefault()
  }

  target?.addEventListener('beforeunload', onBeforeUnload)
  onScopeDispose(() => target?.removeEventListener('beforeunload', onBeforeUnload))
}
