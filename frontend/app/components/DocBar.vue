<script setup lang="ts">
/** 변환 결과 상단: 제목, 수정·경고 배지, 되돌리기와 복사 버튼. */
defineProps<{
  title: string
  modified: boolean
  warningCount: number
  copied: boolean
}>()
const emit = defineEmits<{ reset: [], copy: [] }>()
</script>

<template>
  <div class="docbar">
    <div class="doc-heading">
      <h1 class="doc-title">
        {{ title || '(제목 없음)' }}
      </h1>
      <span
        v-if="modified"
        class="badge badge-orange"
      >수정됨</span>
      <span
        v-if="warningCount"
        class="badge badge-yellow"
      >경고 {{ warningCount }}</span>
    </div>
    <div class="doc-actions">
      <button
        class="btn"
        :disabled="!modified"
        @click="emit('reset')"
      >
        되돌리기
      </button>
      <button
        class="btn btn-primary"
        :class="{ 'btn-done': copied }"
        @click="emit('copy')"
      >
        {{ copied ? '✓ 복사됨' : 'HTML 복사' }}
      </button>
    </div>
  </div>
</template>

<style scoped>
.docbar { display: flex; align-items: center; gap: 12px; flex: none; }
.doc-heading { display: flex; align-items: center; gap: 8px; flex: 1; min-width: 0; }
.doc-title { margin: 0; font-size: 20px; letter-spacing: -0.02em; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.doc-actions { display: flex; gap: 8px; flex: none; }

@media (max-width: 900px) {
  .docbar { flex-wrap: wrap; }
}
</style>
