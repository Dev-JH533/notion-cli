import { afterEach, describe, expect, it, vi } from 'vitest'
import { useClipboardCopy } from '../app/composables/useClipboardCopy'

describe('useClipboardCopy', () => {
  afterEach(() => vi.useRealTimers())

  it('복사하면 잠깐 복사됨을 표시한다', async () => {
    vi.useFakeTimers()
    const writeText = vi.fn(async () => {})
    const c = useClipboardCopy({ writeText, doneMs: 1000 })
    await c.copy('<p>a</p>')
    expect(writeText).toHaveBeenCalledWith('<p>a</p>')
    expect(c.copied.value).toBe(true)
    vi.advanceTimersByTime(1000)
    expect(c.copied.value).toBe(false)
  })

  it('실패하면 직접 복사하라고 안내한다', async () => {
    const c = useClipboardCopy({
      writeText: async () => {
        throw new Error('denied')
      },
    })
    await c.copy('x')
    expect(c.copied.value).toBe(false)
    expect(c.error.value).toContain('직접 복사')
  })
})
