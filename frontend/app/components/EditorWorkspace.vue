<script setup lang="ts">
import { useSplitPane } from '~/composables/useSplitPane'
import { findElementAt, indexHtml, SOURCE_ATTR, sourceStartOf } from '~/utils/htmlSourceMap'
import { scrollTopToReveal } from '~/utils/previewScroll'

/** HTML 편집기와 미리보기. 편집기 커서가 있는 요소를 미리보기에서 강조하고, 미리보기를 클릭하면 편집기의 해당 위치로 간다. */
const draft = defineModel<string>({ required: true })
const props = defineProps<{
  /** 입력이 멈춘 뒤 반영되는 미리보기용 HTML */
  previewHtml: string
}>()

// 편집기와 미리보기 사이 막대를 끌어 너비를 조절한다.
const { container, ratio, dragging, columns, startDrag, nudge, reset } = useSplitPane()

// 편집기 커서 위치 → 미리보기 요소 강조
const selection = ref<{ from: number, to: number } | null>(null)
const sourceIndex = computed(() => indexHtml(props.previewHtml))
// 입력 중에는 소스와 미리보기가 잠시 다르므로, 미리보기가 따라잡은 뒤에만 위치를 계산한다.
const activeId = computed(() => {
  if (!selection.value || draft.value !== props.previewHtml) return null
  return findElementAt(sourceIndex.value, selection.value.from, selection.value.to)?.id ?? null
})
const previewEl = ref<HTMLElement | null>(null)

function highlight(id: number | null) {
  const root = previewEl.value
  if (!root) return
  root.querySelector('.src-active')?.classList.remove('src-active')
  if (id === null) return
  const el = root.querySelector<HTMLElement>(`[${SOURCE_ATTR}="${id}"]`)
  if (!el) return
  el.classList.add('src-active')
  const top = scrollTopToReveal(el.getBoundingClientRect(), root.getBoundingClientRect(), root.scrollTop)
  if (top !== null) root.scrollTo({ top, behavior: 'smooth' })
}
// 미리보기를 다시 그리면 강조가 사라지므로 내용이 바뀔 때도 다시 적용한다.
watch([activeId, sourceIndex], ([id]) => highlight(id), { flush: 'post' })

// 미리보기 클릭 → 편집기 커서를 그 요소의 시작 태그로 옮긴다. 커서가 옮겨지면 위 강조도 같은 요소로 맞춰진다.
const editor = ref<{ revealAt: (pos: number) => void } | null>(null)

function onPreviewClick(event: MouseEvent) {
  const target = (event.target as Element | null)?.closest(`[${SOURCE_ATTR}]`)
  if (!target || !previewEl.value?.contains(target)) return
  // 미리보기 안의 링크로 이동하지 않는다.
  if (target.closest('a')) event.preventDefault()
  // 글자를 드래그해 선택한 경우와, 입력 중이라 미리보기가 소스와 다른 경우는 위치가 맞지 않으므로 무시한다.
  if (!window.getSelection()?.isCollapsed || draft.value !== props.previewHtml) return
  const pos = sourceStartOf(sourceIndex.value, target.getAttribute(SOURCE_ATTR))
  if (pos !== null) editor.value?.revealAt(pos)
}
</script>

<template>
  <div
    ref="container"
    class="workspace"
    :class="{ 'is-resizing': dragging }"
    :style="{ gridTemplateColumns: columns }"
  >
    <div class="pane card">
      <div class="pane-head">
        <span class="pane-title">HTML 편집</span>
      </div>
      <HtmlEditor
        ref="editor"
        v-model="draft"
        @selection="selection = $event"
      />
    </div>
    <div
      class="splitter"
      role="separator"
      aria-orientation="vertical"
      aria-label="편집기와 미리보기 너비 조절"
      :aria-valuenow="Math.round(ratio * 100)"
      aria-valuemin="0"
      aria-valuemax="100"
      tabindex="0"
      title="끌어서 너비 조절, 두 번 클릭하면 반반으로"
      @pointerdown="startDrag"
      @dblclick="reset()"
      @keydown.left.prevent="nudge(-1)"
      @keydown.right.prevent="nudge(1)"
    />
    <div class="pane card">
      <div class="pane-head">
        <span class="pane-title">미리보기</span>
      </div>
      <!-- 본인 노션 페이지를 변환하고 본인이 고친 결과만 표시한다 -->
      <!-- eslint-disable vue/no-v-html -->
      <article
        ref="previewEl"
        class="preview"
        @click="onPreviewClick"
        v-html="sourceIndex.instrumented"
      />
      <!-- eslint-enable vue/no-v-html -->
    </div>
  </div>
</template>

<style scoped>
.workspace { display: grid; grid-template-columns: minmax(0, 1fr) 12px minmax(0, 1fr); flex: 1; min-height: 320px; }
/* 끄는 동안 편집기 글자가 선택되지 않게 하고, 커서 모양을 화면 어디서나 유지한다. */
.workspace.is-resizing { cursor: col-resize; user-select: none; }
.workspace.is-resizing .pane { pointer-events: none; }
.splitter { position: relative; cursor: col-resize; touch-action: none; outline: none; }
.splitter::after {
  content: ""; position: absolute; top: 50%; left: 50%; width: 4px; height: 40px; transform: translate(-50%, -50%);
  border-radius: var(--radius-round); background: var(--border-strong); transition: background 0.15s, height 0.15s;
}
.splitter:hover::after, .splitter:focus-visible::after, .is-resizing .splitter::after { height: 64px; background: var(--accent); }
.pane { display: flex; flex-direction: column; min-width: 0; min-height: 0; overflow: hidden; }
.pane-head {
  display: flex; align-items: center; height: 38px; padding: 0 14px; flex: none;
  border-bottom: 1px solid var(--border); background: var(--surface-muted);
}
.pane-title { font-size: 12px; font-weight: 600; color: var(--text-sub); text-transform: uppercase; letter-spacing: 0.04em; }
.pane .html-editor { flex: 1; min-height: 0; border: none; }
.preview { flex: 1; padding: 20px 24px; overflow: auto; }
/* v-html로 넣은 요소라서 :deep이 필요하다. */
.preview :deep(.src-active) { outline: 2px solid var(--accent); outline-offset: 2px; border-radius: var(--radius-xs); background-color: var(--accent-soft); }

@media (max-width: 900px) {
  /* 너비 조절 막대가 넣는 인라인 grid-template-columns보다 앞서야 한 줄 배치가 된다. */
  .workspace { grid-template-columns: 1fr !important; gap: 12px; }
  .splitter { display: none; }
  .pane .html-editor, .preview { height: 60vh; flex: none; }
}
</style>
