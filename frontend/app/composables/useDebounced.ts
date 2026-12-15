import { onScopeDispose, ref, watch, type Ref } from 'vue'

/** source가 바뀐 뒤 delayMs 동안 더 바뀌지 않으면 따라가는 값. 입력할 때마다 미리보기를 다시 그리지 않으려고 쓴다. */
export function useDebounced<T>(source: Ref<T>, delayMs: number): Ref<T> & { flush: () => void } {
  const value = ref(source.value) as Ref<T>
  let timer: ReturnType<typeof setTimeout> | undefined

  watch(source, (next) => {
    clearTimeout(timer)
    timer = setTimeout(() => (value.value = next), delayMs)
  })

  /** 기다리지 않고 바로 맞춘다. 새 변환 결과를 불러올 때 쓴다. */
  function flush() {
    clearTimeout(timer)
    value.value = source.value
  }

  onScopeDispose(() => clearTimeout(timer))
  return Object.assign(value, { flush })
}
