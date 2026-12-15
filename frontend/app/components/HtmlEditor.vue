<script setup lang="ts">
import { basicSetup, EditorView } from 'codemirror'
import { html } from '@codemirror/lang-html'

/** CodeMirror 6 기반 HTML 편집기. v-model로 문자열을 주고받는다. */
const model = defineModel<string>({ required: true })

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

onBeforeUnmount(() => view?.destroy())
</script>

<template>
  <div
    ref="host"
    class="html-editor"
  />
</template>

<style>
.html-editor { border: 1px solid #ddd; height: 100%; min-height: 400px; overflow: hidden; }
.html-editor .cm-editor { height: 100%; font-size: 13px; }
.html-editor .cm-scroller { overflow: auto; }
</style>
