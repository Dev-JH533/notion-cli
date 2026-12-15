import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { effectScope, nextTick, ref } from 'vue'
import { useDebounced } from '../app/composables/useDebounced'

describe('useDebounced', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  function setup() {
    const scope = effectScope()
    const source = ref('a')
    const debounced = scope.run(() => useDebounced(source, 200))!
    return { scope, source, debounced }
  }

  it('입력이 멈춘 뒤 지연 시간이 지나야 따라간다', async () => {
    const { source, debounced } = setup()
    source.value = 'ab'
    await nextTick()
    vi.advanceTimersByTime(100)
    source.value = 'abc'
    await nextTick()
    vi.advanceTimersByTime(199)
    expect(debounced.value).toBe('a')
    vi.advanceTimersByTime(1)
    expect(debounced.value).toBe('abc')
  })

  it('flush하면 바로 맞춘다', async () => {
    const { source, debounced } = setup()
    source.value = 'new'
    await nextTick()
    debounced.flush()
    expect(debounced.value).toBe('new')
    vi.advanceTimersByTime(500)
    expect(debounced.value).toBe('new')
  })

  it('scope가 끝나면 대기 중인 갱신을 취소한다', async () => {
    const { scope, source, debounced } = setup()
    source.value = 'late'
    await nextTick()
    scope.stop()
    vi.advanceTimersByTime(500)
    expect(debounced.value).toBe('a')
  })
})
