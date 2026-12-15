<script setup lang="ts">
import type { ConvertResponse } from '~/types/convert'

const pageUrl = ref('')
const loading = ref(false)
const error = ref('')
const result = ref<ConvertResponse | null>(null)
const tab = ref<'preview' | 'source'>('preview')
const copied = ref(false)

async function convert() {
  loading.value = true
  error.value = ''
  result.value = null
  try {
    result.value = await $fetch<ConvertResponse>('/api/convert', {
      method: 'POST',
      body: { pageUrl: pageUrl.value },
    })
  }
  catch (e: unknown) {
    const data = (e as { data?: { detail?: string } }).data
    error.value = data?.detail ?? '변환에 실패했습니다. 백엔드가 실행 중인지 확인하세요.'
  }
  finally {
    loading.value = false
  }
}

async function copyHtml() {
  if (!result.value) return
  await navigator.clipboard.writeText(result.value.html)
  copied.value = true
  setTimeout(() => (copied.value = false), 1500)
}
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
        <button
          :class="{ active: tab === 'preview' }"
          @click="tab = 'preview'"
        >
          미리보기
        </button>
        <button
          :class="{ active: tab === 'source' }"
          @click="tab = 'source'"
        >
          HTML 소스
        </button>
        <button
          class="primary"
          @click="copyHtml"
        >
          {{ copied ? '복사됨' : 'HTML 복사' }}
        </button>
      </div>

      <!-- 본인 노션 페이지를 변환한 결과만 표시한다 -->
      <!-- eslint-disable vue/no-v-html -->
      <article
        v-if="tab === 'preview'"
        class="preview"
        v-html="result.html"
      />
      <!-- eslint-enable vue/no-v-html -->
      <pre
        v-else
        class="source"
      >{{ result.html }}</pre>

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
.page { max-width: 860px; margin: 0 auto; padding: 24px; }
.input-row { display: flex; gap: 8px; }
.input-row input { flex: 1; padding: 8px; }
button { padding: 6px 12px; cursor: pointer; }
button.active { font-weight: bold; }
button.primary { margin-left: auto; }
.toolbar { display: flex; gap: 6px; margin: 12px 0; }
.error { color: #d44c47; }
.warnings { background: #fbf3db; padding: 8px 8px 8px 28px; }
.preview { border: 1px solid #ddd; padding: 16px; }
.source { background: #f6f6f4; padding: 12px; overflow: auto; white-space: pre-wrap; word-break: break-all; }
.hint { color: #787774; font-size: 0.9em; }
</style>
