import { describe, expect, it, vi } from 'vitest'
import { useImageZip } from '../app/composables/useImageZip'

describe('useImageZip', () => {
  const blob = new Blob(['PK'])

  it('받은 zip을 제목 기반 이름으로 저장한다', async () => {
    const fetchZip = vi.fn(async () => ({ blob, missing: 0 }))
    const save = vi.fn()
    const zip = useImageZip({ fetchZip, save })

    const pending = zip.download('page-1', '내 글')
    expect(zip.downloading.value).toBe(true)
    await pending

    expect(fetchZip).toHaveBeenCalledWith('/api/pages/page-1/images.zip')
    expect(save).toHaveBeenCalledWith(blob, '내_글_images.zip')
    expect(zip.downloading.value).toBe(false)
    expect(zip.error.value).toBe('')
    expect(zip.notice.value).toBe('')
  })

  it('누락이 있으면 안내를 남긴다', async () => {
    const zip = useImageZip({ fetchZip: async () => ({ blob, missing: 2 }), save: vi.fn() })
    await zip.download('p', 't')
    expect(zip.notice.value).toContain('2개')
  })

  it('실패하면 오류 메시지를 남기고 저장하지 않는다', async () => {
    const save = vi.fn()
    const zip = useImageZip({
      fetchZip: async () => {
        throw new Error('이 페이지에는 이미지가 없습니다.')
      },
      save,
    })
    await zip.download('p', 't')
    expect(zip.error.value).toBe('이 페이지에는 이미지가 없습니다.')
    expect(save).not.toHaveBeenCalled()
    expect(zip.downloading.value).toBe(false)
  })

  it('받는 중에는 다시 요청하지 않는다', async () => {
    let finish!: () => void
    const fetchZip = vi.fn(() => new Promise<{ blob: Blob, missing: number }>((resolve) => {
      finish = () => resolve({ blob, missing: 0 })
    }))
    const zip = useImageZip({ fetchZip, save: vi.fn() })
    const first = zip.download('p', 't')
    await zip.download('p', 't')
    finish()
    await first
    expect(fetchZip).toHaveBeenCalledTimes(1)
  })

  it('clear로 안내와 오류를 지운다', async () => {
    const zip = useImageZip({ fetchZip: async () => ({ blob, missing: 1 }), save: vi.fn() })
    await zip.download('p', 't')
    zip.clear()
    expect(zip.notice.value).toBe('')
  })
})
