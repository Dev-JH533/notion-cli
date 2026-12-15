<script setup lang="ts">
import type { ConvertResponse } from '~/types/convert'
import { useDebounced } from '~/composables/useDebounced'
import { useHtmlDraft } from '~/composables/useHtmlDraft'
import { useImageZip } from '~/composables/useImageZip'
import { findElementAt, indexHtml, SOURCE_ATTR } from '~/utils/htmlSourceMap'

const pageUrl = ref('')
const loading = ref(false)
const error = ref('')
const result = ref<ConvertResponse | null>(null)
const copied = ref(false)

const { draft, isModified, load, reset } = useHtmlDraft()
const imageZip = useImageZip()
// 입력할 때마다 미리보기를 다시 그리지 않도록 잠깐 기다렸다 반영한다.
const previewHtml = useDebounced(draft, 250)

// 편집기 커서 위치 → 미리보기 요소 강조
const selection = ref<{ from: number, to: number } | null>(null)
const sourceIndex = computed(() => indexHtml(previewHtml.value))
// 입력 중에는 소스와 미리보기가 잠시 다르므로, 미리보기가 따라잡은 뒤에만 위치를 계산한다.
const activeId = computed(() => {
  if (!selection.value || draft.value !== previewHtml.value) return null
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
  // 미리보기 영역 밖에 있을 때만 스크롤한다. 요소가 위쪽 1/3 지점에 오게 한다.
  const r = el.getBoundingClientRect()
  const c = root.getBoundingClientRect()
  if (r.top < c.top || r.bottom > c.bottom) {
    root.scrollTo({ top: root.scrollTop + r.top - c.top - c.height / 3, behavior: 'smooth' })
  }
}
// 미리보기를 다시 그리면 강조가 사라지므로 내용이 바뀔 때도 다시 적용한다.
watch([activeId, sourceIndex], ([id]) => highlight(id), { flush: 'post' })

async function convert() {
  // 수정 내용은 저장하지 않으므로 새 변환 전에 확인한다.
  if (isModified.value && !confirm('수정한 내용이 사라집니다. 새로 변환할까요?')) return
  loading.value = true
  error.value = ''
  try {
    const response = await $fetch<ConvertResponse>('/api/convert', {
      method: 'POST',
      body: { pageUrl: pageUrl.value },
    })
    result.value = response
    imageZip.clear()
    selection.value = null
    load(response.html)
    previewHtml.flush()
  }
  catch (e: unknown) {
    const data = (e as { data?: { detail?: string } }).data
    error.value = data?.detail ?? '변환에 실패했습니다. 백엔드가 실행 중인지 확인하세요.'
  }
  finally {
    loading.value = false
  }
}

function resetDraft() {
  if (!confirm('수정한 내용을 버리고 변환 결과로 되돌릴까요?')) return
  reset()
  previewHtml.flush()
}

async function copyHtml() {
  await navigator.clipboard.writeText(draft.value)
  copied.value = true
  setTimeout(() => (copied.value = false), 1500)
}

// 수정한 상태에서 탭을 닫거나 새로고침하면 브라우저가 확인 창을 띄운다.
function warnBeforeLeave(event: BeforeUnloadEvent) {
  if (isModified.value) event.preventDefault()
}
onMounted(() => window.addEventListener('beforeunload', warnBeforeLeave))
onBeforeUnmount(() => window.removeEventListener('beforeunload', warnBeforeLeave))
</script>

<template>
  <main class="page">
    <h1>Notion → Tistory</h1>

    <form
      class="input-row"
      @submit.prevent="convert"
    >
      <input
        v-model="pageUrl"
        type="text"
        placeholder="노션 페이지 URL"
        required
      >
      <button
        type="submit"
        :disabled="loading"
      >
        {{ loading ? '변환 중…' : '변환' }}
      </button>
    </form>

    <p
      v-if="error"
      class="error"
    >
      {{ error }}
    </p>

    <section v-if="result">
      <h2>{{ result.title || '(제목 없음)' }}</h2>

      <ul
        v-if="result.warnings.length"
        class="warnings"
      >
        <li
          v-for="w in result.warnings"
          :key="w"
        >
          ⚠ {{ w }}
        </li>
      </ul>

      <div class="toolbar">
        <span
          v-if="isModified"
          class="badge"
        >수정됨</span>
        <button
          :disabled="!isModified"
          @click="resetDraft"
        >
          변환 결과로 되돌리기
        </button>
        <button
          class="primary"
          @click="copyHtml"
        >
          {{ copied ? '복사됨' : 'HTML 복사' }}
        </button>
      </div>

      <div class="workspace">
        <div class="pane">
          <div class="pane-title">
            HTML 편집
          </div>
          <HtmlEditor
            v-model="draft"
            @selection="selection = $event"
          />
        </div>
        <div class="pane">
          <div class="pane-title">
            미리보기
          </div>
          <!-- 본인 노션 페이지를 변환하고 본인이 고친 결과만 표시한다 -->
          <!-- eslint-disable vue/no-v-html -->
          <article
            ref="previewEl"
            class="preview"
            v-html="sourceIndex.instrumented"
          />
          <!-- eslint-enable vue/no-v-html -->
        </div>
      </div>

      <div
        v-if="result.images.length"
        class="images"
      >
        <h3>이미지 {{ result.images.length }}개</h3>
        <div class="toolbar">
          <button
            :disabled="imageZip.downloading.value"
            @click="imageZip.download(result.pageId, result.title)"
          >
            {{ imageZip.downloading.value ? '이미지 받는 중…' : '이미지 zip 받기' }}
          </button>
        </div>
        <p class="hint">
          zip 안의 파일은 본문 박스와 같은 번호가 붙어 있습니다. Tistory에서 박스를 지우고 같은 번호 파일을 올리세요.
          zip은 노션 원본 페이지를 다시 조회해 만들므로, 편집기에서 박스를 고쳐도 번호는 바뀌지 않습니다.
        </p>
        <p
          v-if="imageZip.error.value"
          class="error"
        >
          {{ imageZip.error.value }}
        </p>
        <p
          v-if="imageZip.notice.value"
          class="notice"
        >
          ⚠ {{ imageZip.notice.value }}
        </p>
        <ol>
          <li
            v-for="img in result.images"
            :key="img.index"
          >
            {{ img.fileName }}<span v-if="img.caption"> — {{ img.caption }}</span>
            <small v-if="img.external"> (외부 링크)</small>
          </li>
        </ol>
      </div>
    </section>
  </main>
</template>

<style>
body { margin: 0; font-family: system-ui, sans-serif; color: #37352f; }
.page { padding: 20px 32px; }
.input-row { display: flex; gap: 8px; }
.input-row input { flex: 1; padding: 8px; }
button { padding: 6px 12px; cursor: pointer; }
button:disabled { cursor: default; }
button.primary { margin-left: auto; }
.toolbar { display: flex; gap: 6px; align-items: center; margin: 12px 0; }
.badge { background: #fbecdd; color: #d9730d; border-radius: 4px; padding: 2px 8px; font-size: 0.85em; }
.error { color: #d44c47; }
.warnings { background: #fbf3db; padding: 8px 8px 8px 28px; }
.notice { background: #fbf3db; padding: 8px; }
.workspace { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; height: 75vh; }
.pane { display: flex; flex-direction: column; min-width: 0; min-height: 0; }
.pane-title { font-size: 0.85em; color: #787774; margin-bottom: 4px; }
.pane .html-editor { flex: 1; min-height: 0; }
.preview { flex: 1; border: 1px solid #ddd; padding: 16px; overflow: auto; }
.preview .src-active { outline: 2px solid #2383e2; outline-offset: 2px; border-radius: 2px; background-color: rgba(35, 131, 226, 0.08); }
.hint { color: #787774; font-size: 0.9em; }
@media (max-width: 900px) {
  .workspace { grid-template-columns: 1fr; height: auto; }
  .pane .html-editor, .preview { height: 60vh; flex: none; }
}
</style>
