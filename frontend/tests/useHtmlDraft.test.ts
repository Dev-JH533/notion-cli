import { describe, expect, it } from 'vitest'
import { useHtmlDraft } from '../app/composables/useHtmlDraft'

describe('useHtmlDraft', () => {
  it('새 결과를 불러오면 수정되지 않은 상태다', () => {
    const d = useHtmlDraft()
    d.load('<p>a</p>')
    expect(d.draft.value).toBe('<p>a</p>')
    expect(d.isModified.value).toBe(false)
  })

  it('draft를 고치면 수정됨으로 바뀌고, 되돌리면 원래대로 돌아간다', () => {
    const d = useHtmlDraft()
    d.load('<p>a</p>')
    d.draft.value = '<p>b</p>'
    expect(d.isModified.value).toBe(true)
    d.reset()
    expect(d.draft.value).toBe('<p>a</p>')
    expect(d.isModified.value).toBe(false)
  })

  it('다시 불러오면 이전 수정 내용을 버린다', () => {
    const d = useHtmlDraft()
    d.load('<p>a</p>')
    d.draft.value = '<p>수정</p>'
    d.load('<p>새 결과</p>')
    expect(d.original.value).toBe('<p>새 결과</p>')
    expect(d.draft.value).toBe('<p>새 결과</p>')
    expect(d.isModified.value).toBe(false)
  })

  it('고친 뒤 원래 내용으로 다시 맞추면 수정됨이 아니다', () => {
    const d = useHtmlDraft()
    d.load('<p>a</p>')
    d.draft.value = '<p>ab</p>'
    d.draft.value = '<p>a</p>'
    expect(d.isModified.value).toBe(false)
  })
})
