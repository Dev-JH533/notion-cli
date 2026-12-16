import { describe, expect, it } from 'vitest'
import { effectScope } from 'vue'
import { useSplitPane } from '../app/composables/useSplitPane'

function memoryStorage(initial: Record<string, string> = {}) {
  const data = { ...initial }
  return {
    data,
    getItem: (k: string) => data[k] ?? null,
    setItem: (k: string, v: string) => void (data[k] = v),
  }
}

function setup(initial: Record<string, string> = {}) {
  const storage = memoryStorage(initial)
  const scope = effectScope()
  const split = scope.run(() => useSplitPane({ storage, storageKey: 'k', step: 0.1 }))!
  return { storage, split }
}

describe('useSplitPane', () => {
  it('저장한 비율이 없으면 반반으로 시작한다', () => {
    const { split } = setup()
    expect(split.ratio.value).toBe(0.5)
    expect(split.columns.value).toBe('minmax(0, 0.5fr) 12px minmax(0, 0.5fr)')
  })

  it('저장한 비율을 불러온다', () => {
    const { split } = setup({ k: '0.7' })
    expect(split.ratio.value).toBe(0.7)
  })

  it('화살표로 움직이면 비율을 바꾸고 기억한다', () => {
    const { split, storage } = setup()
    split.nudge(1)
    expect(split.ratio.value).toBeCloseTo(0.6)
    expect(Number(storage.data.k)).toBeCloseTo(0.6)
  })

  it('reset하면 반반으로 돌아간다', () => {
    const { split, storage } = setup({ k: '0.3' })
    split.reset()
    expect(split.ratio.value).toBe(0.5)
    expect(storage.data.k).toBe('0.5')
  })
})
