import { describe, expect, it } from 'vitest'
import { effectScope } from 'vue'
import { useLeaveGuard } from '../app/composables/useLeaveGuard'

function fakeTarget() {
  const listeners = new Set<EventListener>()
  return {
    listeners,
    addEventListener: (_type: string, fn: EventListener) => void listeners.add(fn),
    removeEventListener: (_type: string, fn: EventListener) => void listeners.delete(fn),
    fire() {
      const event = {
        defaultPrevented: false,
        preventDefault() {
          this.defaultPrevented = true
        },
      }
      listeners.forEach(fn => fn(event as unknown as Event))
      return event.defaultPrevented
    },
  }
}

function setup(dirty: { value: boolean }) {
  const target = fakeTarget()
  const scope = effectScope()
  scope.run(() => useLeaveGuard(() => dirty.value, { target: target as unknown as Window }))
  return { target, scope }
}

describe('useLeaveGuard', () => {
  it('수정한 내용이 있으면 창 닫기를 막아 확인 창을 띄운다', () => {
    const { target } = setup({ value: true })
    expect(target.fire()).toBe(true)
  })

  it('수정한 내용이 없으면 막지 않는다', () => {
    const { target } = setup({ value: false })
    expect(target.fire()).toBe(false)
  })

  it('수정 여부는 창을 닫는 순간의 값으로 판단한다', () => {
    const dirty = { value: false }
    const { target } = setup(dirty)
    dirty.value = true
    expect(target.fire()).toBe(true)
  })

  it('scope가 끝나면 이벤트 등록을 푼다', () => {
    const { target, scope } = setup({ value: true })
    scope.stop()
    expect(target.listeners.size).toBe(0)
  })

  it('window가 없는 환경에서는 아무것도 하지 않는다', () => {
    const scope = effectScope()
    expect(() => scope.run(() => useLeaveGuard(() => true, { target: null }))).not.toThrow()
    scope.stop()
  })
})
