<script setup lang="ts">
import type { ImageRef } from '~/types/convert'
import { useImageInsert } from '~/composables/useImageInsert'
import { useImageZip } from '~/composables/useImageZip'

/** 이미지 목록, zip 받기, Tistory에 올린 이미지를 박스 자리에 넣기. */
const props = defineProps<{
  pageId: string
  title: string
  images: ImageRef[]
  /** 지금 편집 중인 HTML. 이미지를 넣을 대상이다. */
  html: string
}>()
const emit = defineEmits<{ insert: [html: string] }>()

const { downloading, error: zipError, notice: zipNotice, download, clear: clearZip } = useImageZip()
const { source, maxWidth, warnings, message, measure, clear: clearInsert, apply } = useImageInsert()

// 새 변환 결과가 오면 이전 안내를 지우고, 노션 이미지 URL이 만료되기 전에 원본 크기를 읽어 둔다. 기다리지 않는다.
watch(() => props.images, (images) => {
  clearZip()
  clearInsert()
  void measure(images)
}, { immediate: true })

function insert() {
  const html = apply(props.html, props.images)
  if (html !== null) emit('insert', html)
}
</script>

<template>
  <section class="images card">
    <div class="images-head">
      <span class="images-title">이미지 {{ images.length }}개</span>
      <span
        class="images-hint"
        title="zip 안의 파일은 본문 박스와 같은 번호가 붙어 있습니다. Tistory는 올린 파일 이름을 남기지 않으므로, 아래 '이미지 넣기'는 올린 순서대로 1번 박스부터 채웁니다."
      >zip 파일을 번호 순서대로 Tistory에 올린 뒤, HTML 모드 내용을 아래에 붙여넣으세요.</span>
      <button
        class="btn btn-primary btn-sm"
        :disabled="downloading"
        @click="download(pageId, title)"
      >
        {{ downloading ? '받는 중…' : '이미지 zip 받기' }}
      </button>
    </div>
    <p
      v-if="zipError"
      class="banner banner-error"
    >
      {{ zipError }}
    </p>
    <p
      v-if="zipNotice"
      class="banner banner-warn"
    >
      {{ zipNotice }}
    </p>
    <ol class="image-grid">
      <li
        v-for="img in images"
        :key="img.index"
        class="image-chip"
        :title="img.caption ? `${img.fileName} — ${img.caption}` : img.fileName"
      >
        <span class="image-no">{{ img.index }}</span>
        <span class="image-name">{{ img.fileName }}</span>
        <span
          v-if="img.external"
          class="image-ext"
        >외부</span>
      </li>
    </ol>
    <form
      class="image-insert"
      @submit.prevent="insert"
    >
      <textarea
        v-model="source"
        class="input"
        rows="2"
        placeholder="Tistory HTML 모드의 내용을 통째로 붙여넣으세요. 이미지 코드만 골라 박스 자리에 넣습니다."
        aria-label="Tistory HTML"
      />
      <label class="image-insert-width">
        최대 폭
        <input
          v-model.number="maxWidth"
          class="input"
          type="number"
          min="100"
          step="10"
        >
        px
      </label>
      <button
        type="submit"
        class="btn btn-sm"
        :disabled="!source.trim()"
      >
        이미지 넣기
      </button>
    </form>
    <ul
      v-if="warnings.length"
      class="banner banner-warn insert-warnings"
    >
      <li
        v-for="w in warnings"
        :key="w"
      >
        {{ w }}
      </li>
    </ul>
    <p
      v-if="message"
      class="insert-done"
    >
      {{ message }}
    </p>
  </section>
</template>

<style scoped>
/* 하단에 두되 높이를 제한해 스크롤 없이 보이게 한다. */
.images { display: flex; flex-direction: column; gap: 8px; flex: none; padding: 10px 14px 12px; }
.images-head { display: flex; align-items: center; gap: 12px; }
.images-title { font-size: 12px; font-weight: 600; color: var(--text-sub); text-transform: uppercase; letter-spacing: 0.04em; }
.images-hint { flex: 1; min-width: 0; color: var(--text-sub); font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.image-grid {
  display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 6px;
  max-height: 68px; overflow: auto; margin: 0; padding: 0; list-style: none;
}
.image-chip {
  display: flex; align-items: center; gap: 6px; height: 28px; padding: 0 8px 0 4px; min-width: 0;
  border: 1px solid var(--border); border-radius: var(--radius-xs); background: var(--surface-muted); font-size: 12px;
}
.image-no {
  display: grid; place-items: center; flex: none; min-width: 20px; height: 20px; padding: 0 4px; border-radius: var(--radius-xs);
  background: var(--accent); color: var(--on-accent); font-size: 11px; font-weight: 700;
}
.image-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.image-ext { flex: none; color: var(--text-sub); font-size: 11px; }
.image-insert { display: flex; align-items: center; gap: 8px; }
.image-insert textarea { flex: 1; min-width: 0; height: 44px; padding: 6px 10px; resize: vertical; font-size: 12px; }
.image-insert-width { display: flex; align-items: center; gap: 4px; flex: none; color: var(--text-sub); font-size: 12px; }
.image-insert-width .input { width: 64px; height: 28px; padding: 0 6px; }
.insert-warnings { padding-left: 32px; }
.insert-done { margin: 0; color: var(--success); font-size: 12px; }

@media (max-width: 900px) {
  .images-hint { white-space: normal; }
  .image-insert { flex-wrap: wrap; }
  .image-insert textarea { flex-basis: 100%; }
}
</style>
