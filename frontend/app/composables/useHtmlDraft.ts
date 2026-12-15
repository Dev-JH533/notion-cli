import { computed, ref } from 'vue'

/**
 * 변환 결과(original)와 사용자가 고친 HTML(draft)을 함께 관리한다.
 * 저장하지 않으므로 새로 변환하거나 창을 닫으면 수정 내용이 사라진다.
 */
export function useHtmlDraft() {
  const original = ref('')
  const draft = ref('')
  const isModified = computed(() => draft.value !== original.value)

  /** 새 변환 결과를 불러온다. 이전 수정 내용은 버린다. */
  function load(html: string) {
    original.value = html
    draft.value = html
  }

  /** 수정 내용을 버리고 변환 결과로 되돌린다. */
  function reset() {
    draft.value = original.value
  }

  return { original, draft, isModified, load, reset }
}
