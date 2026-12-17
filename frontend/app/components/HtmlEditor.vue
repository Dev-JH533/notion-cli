<script setup lang="ts">
import { basicSetup, EditorView } from 'codemirror'
import { html } from '@codemirror/lang-html'

/** CodeMirror 6 기반 HTML 편집기. v-model로 문자열을 주고받는다. */
const model = defineModel<string>({ required: true })

/** 커서나 선택 영역이 바뀔 때 소스 위치를 알린다. 미리보기에서 해당 요소를 강조하는 데 쓴다. */
const emit = defineEmits<{ selection: [range: { from: number, to: number }] }>()

const host = ref<HTMLElement | null>(null)
let view: EditorView | undefined

onMounted(() => {
  view = new EditorView({
    parent: host.value!,
    doc: model.value,
    extensions: [
      basicSetup,
      html(),
      EditorView.lineWrapping,
      EditorView.updateListener.of((update) => {
        if (update.docChanged) model.value = update.state.doc.toString()
        if (update.docChanged || update.selectionSet) {
          const { from, to } = update.state.selection.main
          emit('selection', { from, to })
        }
      }),
    ],
  })
})

// 바깥에서 값이 바뀌면(새 변환, 되돌리기) 편집기 내용을 맞춘다.
watch(model, (next) => {
  if (view && next !== view.state.doc.toString()) {
    view.dispatch({ changes: { from: 0, to: view.state.doc.length, insert: next } })
  }
})

/** 소스 위치 pos로 커서를 옮기고 그 줄이 보이게 스크롤한다. 미리보기를 클릭했을 때 쓴다. */
function revealAt(pos: number) {
  if (!view) return
  const anchor = Math.min(Math.max(pos, 0), view.state.doc.length)
  view.dispatch({ selection: { anchor }, effects: EditorView.scrollIntoView(anchor, { y: 'center' }) })
  view.focus()
}
// defineExpose 예외. 이유는 docs/frontend-conventions.md의 컴포넌트 절에 있다.
defineExpose({ revealAt })

onBeforeUnmount(() => view?.destroy())
</script>

<template>
  <div
    ref="host"
    class="html-editor"
  />
</template>

<style scoped>
.html-editor { border: 1px solid var(--border); height: 100%; min-height: 400px; overflow: hidden; }
/* CodeMirror가 템플릿 밖에서 만든 DOM이라서 :deep이 필요하다. */
.html-editor :deep(.cm-editor) { height: 100%; font-size: 13px; }
.html-editor :deep(.cm-scroller) { overflow: auto; }
</style>
