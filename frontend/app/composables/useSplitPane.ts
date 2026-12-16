import { computed, onScopeDispose, ref } from 'vue'
import { clampRatio, DEFAULT_RATIO, parseStoredRatio, ratioFromPointer } from '../utils/splitRatio'

type RatioStorage = Pick<Storage, 'getItem' | 'setItem'>

interface Options {
  /** 각 창의 최소 너비(px) */
  minPx?: number
  /** 가운데 막대 너비(px) */
  gutterPx?: number
  /** 키보드 화살표 한 번에 움직이는 비율 */
  step?: number
  storageKey?: string
  /** 비율을 기억할 저장소. 기본은 localStorage, 없으면 기억하지 않는다. */
  storage?: RatioStorage | null
}

function defaultStorage(): RatioStorage | null {
  try {
    return typeof localStorage === 'undefined' ? null : localStorage
  }
  catch {
    return null
  }
}

/** 가운데 막대를 끌어 두 창의 너비를 조절한다. 고른 비율은 브라우저에 기억한다. */
export function useSplitPane(options: Options = {}) {
  const {
    minPx = 280,
    gutterPx = 12,
    step = 0.02,
    storageKey = 'notion-cli:split-ratio',
    storage = defaultStorage(),
  } = options

  const container = ref<HTMLElement | null>(null)
  const ratio = ref(parseStoredRatio(storage?.getItem(storageKey) ?? null))
  const dragging = ref(false)

  const columns = computed(() => {
    const r = ratio.value
    return `minmax(0, ${r}fr) ${gutterPx}px minmax(0, ${1 - r}fr)`
  })

  function width() {
    return container.value?.getBoundingClientRect().width ?? 0
  }

  function save() {
    storage?.setItem(storageKey, String(ratio.value))
  }

  function set(next: number) {
    const w = width()
    ratio.value = w > 0 ? clampRatio(next, w, minPx) : next
  }

  function onMove(e: PointerEvent) {
    const el = container.value
    if (!el) return
    const rect = el.getBoundingClientRect()
    ratio.value = ratioFromPointer(e.clientX, rect.left, rect.width, minPx)
  }

  function stopDrag() {
    if (!dragging.value) return
    dragging.value = false
    window.removeEventListener('pointermove', onMove)
    window.removeEventListener('pointerup', stopDrag)
    window.removeEventListener('pointercancel', stopDrag)
    save()
  }

  function startDrag(e: PointerEvent) {
    if (e.button !== 0) return
    e.preventDefault()
    dragging.value = true
    window.addEventListener('pointermove', onMove)
    window.addEventListener('pointerup', stopDrag)
    window.addEventListener('pointercancel', stopDrag)
  }

  /** 화살표 키로 조금씩 움직인다. */
  function nudge(direction: -1 | 1) {
    set(ratio.value + step * direction)
    save()
  }

  /** 반반으로 되돌린다. 막대를 두 번 클릭할 때 쓴다. */
  function reset() {
    ratio.value = DEFAULT_RATIO
    save()
  }

  onScopeDispose(stopDrag)

  return { container, ratio, dragging, columns, startDrag, nudge, reset }
}
