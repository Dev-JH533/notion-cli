<script setup lang="ts">
/** 상단 바: 로고와 노션 URL 입력. */
const pageUrl = defineModel<string>({ required: true })
defineProps<{ loading: boolean }>()
const emit = defineEmits<{ submit: [] }>()
</script>

<template>
  <header class="topbar">
    <div class="brand">
      <span
        class="brand-mark"
        aria-hidden="true"
      >NC</span>
      <div class="brand-text">
        <span class="brand-name">Notion CLI</span>
        <span class="brand-desc">Notion 발행글 HTML 변환기</span>
      </div>
    </div>

    <form
      class="url-form"
      @submit.prevent="emit('submit')"
    >
      <svg
        class="url-icon"
        viewBox="0 0 24 24"
        aria-hidden="true"
      >
        <path d="M10 14a5 5 0 0 0 7.07 0l3-3a5 5 0 0 0-7.07-7.07l-1.5 1.5M14 10a5 5 0 0 0-7.07 0l-3 3a5 5 0 0 0 7.07 7.07l1.5-1.5" />
      </svg>
      <input
        v-model="pageUrl"
        class="input"
        type="text"
        placeholder="노션 페이지 URL을 붙여넣으세요"
        aria-label="노션 페이지 URL"
        required
      >
      <button
        type="submit"
        class="btn btn-primary"
        :disabled="loading"
      >
        <span
          v-if="loading"
          class="spinner"
          aria-hidden="true"
        />
        {{ loading ? '변환 중…' : '변환' }}
      </button>
    </form>
  </header>
</template>

<style scoped>
.topbar {
  display: flex; align-items: center; gap: 24px;
  height: 60px; padding: 0 24px; flex: none;
  background: var(--surface); border-bottom: 1px solid var(--border);
}
.brand { display: flex; align-items: center; gap: 10px; flex: none; }
.brand-mark {
  display: grid; place-items: center; width: 30px; height: 30px;
  border-radius: var(--radius-sm); background: var(--accent); color: var(--on-accent);
  font-weight: 800; font-size: 12px; letter-spacing: -0.02em;
}
.brand-text { display: flex; flex-direction: column; line-height: 1.2; }
.brand-name { font-weight: 700; font-size: 15px; letter-spacing: -0.01em; }
.brand-desc { font-size: 11px; color: var(--text-sub); }

.url-form { position: relative; display: flex; gap: 8px; flex: 1; max-width: 760px; }
.url-icon {
  position: absolute; left: 12px; top: 50%; width: 16px; height: 16px; transform: translateY(-50%);
  fill: none; stroke: var(--text-sub); stroke-width: 2; stroke-linecap: round; pointer-events: none;
}
.url-form .input { flex: 1; height: 38px; padding: 0 12px 0 36px; }
.url-form .btn { height: 38px; padding: 0 20px; }

@media (max-width: 900px) {
  .topbar { flex-wrap: wrap; height: auto; padding: 12px 16px; gap: 12px; }
  .url-form { flex-basis: 100%; }
}
</style>
