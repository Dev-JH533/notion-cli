<script setup lang="ts">
import type { ConvertResponse } from '~/types/convert'
import { useDebounced } from '~/composables/useDebounced'
import { useHtmlDraft } from '~/composables/useHtmlDraft'

const pageUrl = ref('')
const loading = ref(false)
const error = ref('')
const result = ref<ConvertResponse | null>(null)
const copied = ref(false)

const { draft, isModified, load, reset } = useHtmlDraft()
// 입력할 때마다 미리보기를 다시 그리지 않도록 잠깐 기다렸다 반영한다.
const previewHtml = useDebounced(draft, 250)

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
          <HtmlEditor v-model="draft" />
        </div>
        <div class="pane">
          <div class="pane-title">
            미리보기
          </div>
          <!-- 본인 노션 페이지를 변환하고 본인이 고친 결과만 표시한다 -->
          <!-- eslint-disable vue/no-v-html -->
          <article
            class="preview"
            v-html="previewHtml"
          />
          <!-- eslint-enable vue/no-v-html -->
        </div>
      </div>

      <div
        v-if="result.images.length"
        class="images"
      >
        <h3>이미지 {{ result.images.length }}개</h3>
        <p class="hint">
          zip 다운로드는 다음 단계에서 구현합니다. 본문의 번호 위치에 직접 업로드하세요.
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
.page { max-width: 1400px; margin: 0 auto; padding: 24px; }
.input-row { display: flex; gap: 8px; }
.input-row input { flex: 1; padding: 8px; }
button { padding: 6px 12px; cursor: pointer; }
button:disabled { cursor: default; }
button.primary { margin-left: auto; }
.toolbar { display: flex; gap: 6px; align-items: center; margin: 12px 0; }
.badge { background: #fbecdd; color: #d9730d; border-radius: 4px; padding: 2px 8px; font-size: 0.85em; }
.error { color: #d44c47; }
.warnings { background: #fbf3db; padding: 8px 8px 8px 28px; }
.workspace { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; height: 75vh; }
.pane { display: flex; flex-direction: column; min-width: 0; min-height: 0; }
.pane-title { font-size: 0.85em; color: #787774; margin-bottom: 4px; }
.pane .html-editor { flex: 1; min-height: 0; }
.preview { flex: 1; border: 1px solid #ddd; padding: 16px; overflow: auto; }
.hint { color: #787774; font-size: 0.9em; }
@media (max-width: 900px) {
  .workspace { grid-template-columns: 1fr; height: auto; }
  .pane .html-editor, .preview { height: 60vh; flex: none; }
}
</style>
