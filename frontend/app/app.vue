<script setup lang="ts">
import { useClipboardCopy } from '~/composables/useClipboardCopy'
import { useConvert } from '~/composables/useConvert'
import { useDebounced } from '~/composables/useDebounced'
import { useHtmlDraft } from '~/composables/useHtmlDraft'

/** 화면 전체: 영역을 배치하고, 변환 결과와 편집 중인 HTML을 영역들에 나눠 준다. */
const pageUrl = ref('')
const { loading, error, result, convert } = useConvert()
const { draft, isModified, load, reset } = useHtmlDraft()
const { copied, error: copyError, copy } = useClipboardCopy()
// 입력할 때마다 미리보기를 다시 그리지 않도록 잠깐 기다렸다 반영한다.
const previewHtml = useDebounced(draft, 250)

async function convertPage() {
  // 수정 내용은 저장하지 않으므로 새 변환 전에 확인한다.
  if (isModified.value && !confirm('수정한 내용이 사라집니다. 새로 변환할까요?')) return
  const response = await convert(pageUrl.value)
  if (!response) return
  load(response.html)
  previewHtml.flush()
}

function resetDraft() {
  if (!confirm('수정한 내용을 버리고 변환 결과로 되돌릴까요?')) return
  reset()
  previewHtml.flush()
}

function replaceDraft(html: string) {
  draft.value = html
  previewHtml.flush()
}

// 수정한 상태에서 탭을 닫거나 새로고침하면 브라우저가 확인 창을 띄운다.
function warnBeforeLeave(event: BeforeUnloadEvent) {
  if (isModified.value) event.preventDefault()
}
onMounted(() => window.addEventListener('beforeunload', warnBeforeLeave))
onBeforeUnmount(() => window.removeEventListener('beforeunload', warnBeforeLeave))
</script>

<template>
  <div class="app">
    <AppTopbar
      v-model="pageUrl"
      :loading="loading"
      @submit="convertPage"
    />

    <main class="content">
      <div
        v-if="error"
        class="banner banner-error"
        role="alert"
      >
        {{ error }}
      </div>

      <EmptyGuide v-if="!result" />

      <template v-else>
        <DocBar
          :title="result.title"
          :modified="isModified"
          :warning-count="result.warnings.length"
          :copied="copied"
          @reset="resetDraft"
          @copy="copy(draft)"
        />

        <div
          v-if="copyError"
          class="banner banner-error"
          role="alert"
        >
          {{ copyError }}
        </div>

        <ul
          v-if="result.warnings.length"
          class="banner banner-warn warnings"
        >
          <li
            v-for="w in result.warnings"
            :key="w"
          >
            {{ w }}
          </li>
        </ul>

        <EditorWorkspace
          v-model="draft"
          :preview-html="previewHtml"
        />

        <ImagePanel
          v-if="result.images.length"
          :page-id="result.pageId"
          :title="result.title"
          :images="result.images"
          :html="draft"
          @insert="replaceDraft"
        />
      </template>
    </main>
  </div>
</template>

<style scoped>
/* 화면 높이 안에 편집기, 미리보기, 이미지 목록이 모두 들어오도록 세로 flex로 배치한다. */
.app { display: flex; flex-direction: column; height: 100vh; }
.content {
  display: flex; flex-direction: column; gap: 12px; flex: 1; min-height: 0;
  padding: 16px 24px 20px;
}
.warnings { padding-left: 32px; max-height: 84px; overflow: auto; flex: none; }

@media (max-width: 900px) {
  .app { height: auto; min-height: 100vh; }
  .content { padding: 12px 16px; }
}
</style>
