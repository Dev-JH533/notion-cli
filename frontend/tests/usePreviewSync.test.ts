import { describe, expect, it } from 'vitest'
import { ref } from 'vue'
import { usePreviewSync } from '../app/composables/usePreviewSync'

const HTML = '<div><p>첫 문단</p><p>둘째</p></div>'

function setup(draftHtml = HTML, previewHtml = HTML) {
  const draft = ref(draftHtml)
  const preview = ref(previewHtml)
  return { draft, preview, sync: usePreviewSync(draft, preview) }
}

describe('usePreviewSync', () => {
  it('커서가 있는 가장 안쪽 요소를 강조 대상으로 고른다', () => {
    const { sync } = setup()
    sync.selection.value = { from: HTML.indexOf('둘째'), to: HTML.indexOf('둘째') }
    expect(sync.activeId.value).toBe(2)
  })

  it('커서 정보가 없으면 강조하지 않는다', () => {
    const { sync } = setup()
    expect(sync.activeId.value).toBeNull()
  })

  it('입력 중이라 미리보기가 소스와 다르면 강조하지 않는다', () => {
    const { draft, preview, sync } = setup()
    sync.selection.value = { from: 6, to: 6 }
    draft.value = HTML + 'x'
    expect(sync.activeId.value).toBeNull()
    preview.value = draft.value
    expect(sync.activeId.value).not.toBeNull()
  })

  it('미리보기 클릭은 그 요소의 시작 태그 위치를 돌려준다', () => {
    const { sync } = setup()
    expect(sync.sourceStartForClick('2', true)).toBe(HTML.indexOf('<p>둘째'))
  })

  it('글자를 드래그해 선택한 클릭은 무시한다', () => {
    const { sync } = setup()
    expect(sync.sourceStartForClick('2', false)).toBeNull()
  })

  it('미리보기가 소스를 따라잡기 전의 클릭은 무시한다', () => {
    const { sync } = setup(HTML + 'x', HTML)
    expect(sync.sourceStartForClick('2', true)).toBeNull()
  })

  it('getter로 받은 미리보기 HTML도 따라간다', () => {
    const draft = ref(HTML)
    const props = { previewHtml: HTML }
    const sync = usePreviewSync(draft, () => props.previewHtml)
    expect(sync.sourceStartForClick('1', true)).toBe(HTML.indexOf('<p>첫'))
  })
})
