import { computed, ref, toValue, type MaybeRefOrGetter } from 'vue'
import { findElementAt, indexHtml, sourceStartOf } from '../utils/htmlSourceMap'

export interface SourceRange {
  from: number
  to: number
}

/**
 * 편집기 소스와 미리보기 요소를 잇는다. 커서 위치 → 강조할 요소, 미리보기 클릭 → 옮길 커서 위치를 정한다.
 * 입력 중에는 미리보기가 잠시 소스보다 늦으므로, 미리보기가 소스를 따라잡았을 때만 위치를 계산한다.
 * DOM을 찾고 스크롤하는 일은 컴포넌트가 한다.
 */
export function usePreviewSync(draft: MaybeRefOrGetter<string>, previewHtml: MaybeRefOrGetter<string>) {
  /** 편집기의 커서나 선택 영역 */
  const selection = ref<SourceRange | null>(null)
  const sourceIndex = computed(() => indexHtml(toValue(previewHtml)))
  const inSync = computed(() => toValue(draft) === toValue(previewHtml))

  /** 미리보기에서 강조할 요소 번호. 없으면 null */
  const activeId = computed(() => {
    if (!selection.value || !inSync.value) return null
    return findElementAt(sourceIndex.value, selection.value.from, selection.value.to)?.id ?? null
  })

  /**
   * 미리보기에서 클릭한 요소(data-src 값)의 시작 태그 위치. 편집기 커서를 여기로 옮긴다.
   * 글자를 드래그해 선택했거나 미리보기가 소스와 다르면 위치가 맞지 않으므로 null.
   */
  function sourceStartForClick(sourceId: string | null | undefined, selectionCollapsed: boolean): number | null {
    if (!selectionCollapsed || !inSync.value) return null
    return sourceStartOf(sourceIndex.value, sourceId)
  }

  return { selection, sourceIndex, activeId, sourceStartForClick }
}
