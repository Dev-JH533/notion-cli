<script setup lang="ts">
import type { ConvertResponse } from '~/types/convert'
import { useDebounced } from '~/composables/useDebounced'
import { useHtmlDraft } from '~/composables/useHtmlDraft'
import { useImageInsert } from '~/composables/useImageInsert'
import { useImageZip } from '~/composables/useImageZip'
import { useSplitPane } from '~/composables/useSplitPane'
import { findElementAt, indexHtml, SOURCE_ATTR } from '~/utils/htmlSourceMap'

const pageUrl = ref('')
const loading = ref(false)
const error = ref('')
const result = ref<ConvertResponse | null>(null)
const copied = ref(false)

const { draft, isModified, load, reset } = useHtmlDraft()
const imageZip = useImageZip()
const imageInsert = useImageInsert()
// 편집기와 미리보기 사이 막대를 끌어 너비를 조절한다.
const split = useSplitPane()
const splitContainer = split.container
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
    imageInsert.clear()
    // 노션 이미지 URL이 만료되기 전에 원본 크기를 읽어 둔다. 기다리지 않는다.
    void imageInsert.measure(response.images)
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

function insertUploadedImages() {
  if (!result.value) return
  const html = imageInsert.apply(draft.value, result.value.images)
  if (html === null) return
  draft.value = html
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
  <div class="app">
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
        @submit.prevent="convert"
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

    <main class="content">
      <div
        v-if="error"
        class="banner banner-error"
        role="alert"
      >
        {{ error }}
      </div>

      <section
        v-if="!result"
        class="empty"
      >
        <h1>노션 페이지를 Tistory HTML로 바꿉니다</h1>
        <p class="empty-sub">
          위 입력란에 페이지 URL을 넣고 변환을 누르세요.
        </p>
        <ol class="steps">
          <li class="card">
            <span class="step-no">1</span>
            <div>
              <strong>변환</strong>
              <p>노션 페이지를 불러와 Tistory에 붙여넣을 HTML을 만듭니다.</p>
            </div>
          </li>
          <li class="card">
            <span class="step-no">2</span>
            <div>
              <strong>편집 후 복사</strong>
              <p>필요하면 HTML을 고치고, Tistory 글쓰기의 HTML 모드에 붙여넣습니다.</p>
            </div>
          </li>
          <li class="card">
            <span class="step-no">3</span>
            <div>
              <strong>이미지 올리기</strong>
              <p>이미지 zip을 받아 번호 순서대로 올리고, Tistory HTML을 붙여넣으면 박스 자리에 넣어 줍니다.</p>
            </div>
          </li>
        </ol>
        <section class="url-guide card">
          <div class="url-guide-text">
            <h2>노션 페이지 URL 복사하기</h2>
            <ol class="url-guide-steps">
              <li>노션에서 변환할 페이지를 엽니다.</li>
              <li>오른쪽 위 <kbd>···</kbd> 메뉴를 누릅니다.</li>
              <li><strong>링크 복사</strong>를 누릅니다. 단축키 <kbd>Ctrl</kbd>+<kbd>L</kbd>, Mac <kbd>⌘</kbd>+<kbd>L</kbd></li>
              <li>위 입력란에 붙여넣고 <strong>변환</strong>을 누릅니다.</li>
            </ol>
            <p class="url-guide-note">
              노션 연결(integration)에 공유된 페이지만 변환됩니다. 같은 <kbd>···</kbd> 메뉴의 <strong>연결</strong>에서 추가할 수 있습니다.
            </p>
          </div>
          <!-- 노션 메뉴 위치를 보여주는 단순화한 그림. 실제 화면 캡처는 쓰지 않는다. -->
          <div
            class="mock"
            aria-hidden="true"
          >
            <div class="mock-bar">
              <span class="mock-line mock-w40" />
              <span class="mock-icons">
                <span class="mock-chip">공유</span>
                <span class="mock-dots">···</span>
              </span>
            </div>
            <div class="mock-menu">
              <div class="mock-item mock-item-active">
                <span>🔗 링크 복사</span>
                <span class="mock-key">Ctrl+L</span>
              </div>
              <div class="mock-item">
                <span class="mock-line mock-w60" />
              </div>
              <div class="mock-item">
                <span class="mock-line mock-w45" />
              </div>
              <div class="mock-item">
                <span class="mock-line mock-w55" />
              </div>
            </div>
          </div>
        </section>
      </section>

      <template v-else>
        <div class="docbar">
          <div class="doc-heading">
            <h1 class="doc-title">
              {{ result.title || '(제목 없음)' }}
            </h1>
            <span
              v-if="isModified"
              class="badge badge-orange"
            >수정됨</span>
            <span
              v-if="result.warnings.length"
              class="badge badge-yellow"
            >경고 {{ result.warnings.length }}</span>
          </div>
          <div class="doc-actions">
            <button
              class="btn"
              :disabled="!isModified"
              @click="resetDraft"
            >
              되돌리기
            </button>
            <button
              class="btn btn-primary"
              :class="{ 'btn-done': copied }"
              @click="copyHtml"
            >
              {{ copied ? '✓ 복사됨' : 'HTML 복사' }}
            </button>
          </div>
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

        <div
          ref="splitContainer"
          class="workspace"
          :class="{ 'is-resizing': split.dragging.value }"
          :style="{ gridTemplateColumns: split.columns.value }"
        >
          <div class="pane card">
            <div class="pane-head">
              <span class="pane-title">HTML 편집</span>
            </div>
            <HtmlEditor
              v-model="draft"
              @selection="selection = $event"
            />
          </div>
          <div
            class="splitter"
            role="separator"
            aria-orientation="vertical"
            aria-label="편집기와 미리보기 너비 조절"
            :aria-valuenow="Math.round(split.ratio.value * 100)"
            aria-valuemin="0"
            aria-valuemax="100"
            tabindex="0"
            title="끌어서 너비 조절, 두 번 클릭하면 반반으로"
            @pointerdown="split.startDrag"
            @dblclick="split.reset()"
            @keydown.left.prevent="split.nudge(-1)"
            @keydown.right.prevent="split.nudge(1)"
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
              v-html="sourceIndex.instrumented"
            />
            <!-- eslint-enable vue/no-v-html -->
          </div>
        </div>

        <section
          v-if="result.images.length"
          class="images card"
        >
          <div class="images-head">
            <span class="pane-title">이미지 {{ result.images.length }}개</span>
            <span
              class="images-hint"
              title="zip 안의 파일은 본문 박스와 같은 번호가 붙어 있습니다. Tistory는 올린 파일 이름을 남기지 않으므로, 아래 '이미지 넣기'는 올린 순서대로 1번 박스부터 채웁니다."
            >zip 파일을 번호 순서대로 Tistory에 올린 뒤, HTML 모드 내용을 아래에 붙여넣으세요.</span>
            <button
              class="btn btn-primary btn-sm"
              :disabled="imageZip.downloading.value"
              @click="imageZip.download(result.pageId, result.title)"
            >
              {{ imageZip.downloading.value ? '받는 중…' : '이미지 zip 받기' }}
            </button>
          </div>
          <p
            v-if="imageZip.error.value"
            class="banner banner-error"
          >
            {{ imageZip.error.value }}
          </p>
          <p
            v-if="imageZip.notice.value"
            class="banner banner-warn"
          >
            {{ imageZip.notice.value }}
          </p>
          <ol class="image-grid">
            <li
              v-for="img in result.images"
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
            @submit.prevent="insertUploadedImages"
          >
            <textarea
              v-model="imageInsert.source.value"
              rows="2"
              placeholder="Tistory HTML 모드의 내용을 통째로 붙여넣으세요. 이미지 코드만 골라 박스 자리에 넣습니다."
              aria-label="Tistory HTML"
            />
            <label class="image-insert-width">
              최대 폭
              <input
                v-model.number="imageInsert.maxWidth.value"
                type="number"
                min="100"
                step="10"
              >
              px
            </label>
            <button
              type="submit"
              class="btn btn-sm"
              :disabled="!imageInsert.source.value.trim()"
            >
              이미지 넣기
            </button>
          </form>
          <ul
            v-if="imageInsert.warnings.value.length"
            class="banner banner-warn insert-warnings"
          >
            <li
              v-for="w in imageInsert.warnings.value"
              :key="w"
            >
              {{ w }}
            </li>
          </ul>
          <p
            v-if="imageInsert.message.value"
            class="insert-done"
          >
            {{ imageInsert.message.value }}
          </p>
        </section>
      </template>
    </main>
  </div>
</template>

<style>
/* 화면 높이 안에 편집기, 미리보기, 이미지 목록이 모두 들어오도록 세로 flex로 배치한다. */
.app { display: flex; flex-direction: column; height: 100vh; }

/* 상단 바 */
.topbar {
  display: flex; align-items: center; gap: 24px;
  height: 60px; padding: 0 24px; flex: none;
  background: var(--surface); border-bottom: 1px solid var(--border);
}
.brand { display: flex; align-items: center; gap: 10px; flex: none; }
.brand-mark {
  display: grid; place-items: center; width: 30px; height: 30px;
  border-radius: 8px; background: var(--accent); color: #fff;
  font-weight: 800; font-size: 12px; letter-spacing: -0.02em;
}
.brand-text { display: flex; flex-direction: column; line-height: 1.2; }
.brand-name { font-weight: 700; font-size: 15px; letter-spacing: -0.01em; }
.brand-desc { font-size: 11px; color: var(--text-sub); }

.url-form {
  position: relative; display: flex; gap: 8px; flex: 1; max-width: 760px;
}
.url-icon {
  position: absolute; left: 12px; top: 50%; width: 16px; height: 16px; transform: translateY(-50%);
  fill: none; stroke: var(--text-sub); stroke-width: 2; stroke-linecap: round; pointer-events: none;
}
.url-form input {
  flex: 1; height: 38px; padding: 0 12px 0 36px;
  border: 1px solid var(--border-strong); border-radius: 8px;
  background: var(--bg); font: inherit; color: inherit; outline: none;
  transition: border-color 0.15s, box-shadow 0.15s, background 0.15s;
}
.url-form input:focus { background: var(--surface); border-color: var(--accent); box-shadow: 0 0 0 3px var(--accent-ring); }
.url-form .btn { height: 38px; padding: 0 20px; }

/* 본문 */
.content {
  display: flex; flex-direction: column; gap: 12px; flex: 1; min-height: 0;
  padding: 16px 24px 20px;
}

.warnings { padding-left: 32px; max-height: 84px; overflow: auto; flex: none; }

/* 빈 화면 안내 */
.empty { margin: auto; max-width: 720px; text-align: center; padding: 24px 0 64px; }
.empty h1 { margin: 0 0 8px; font-size: 24px; letter-spacing: -0.02em; }
.empty-sub { margin: 0 0 32px; color: var(--text-sub); }
.steps { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin: 0; padding: 0; list-style: none; text-align: left; }
.steps li { display: flex; gap: 12px; padding: 16px; }
.steps p { margin: 4px 0 0; color: var(--text-sub); font-size: 13px; line-height: 1.5; }
.step-no {
  display: grid; place-items: center; flex: none; width: 24px; height: 24px; border-radius: 50%;
  background: var(--accent-soft); color: var(--accent); font-size: 12px; font-weight: 700;
}

/* 노션 URL 복사 안내 */
.url-guide { display: grid; grid-template-columns: 1fr 260px; gap: 24px; align-items: center; margin-top: 16px; padding: 20px 24px; text-align: left; }
.url-guide h2 { margin: 0 0 10px; font-size: 15px; }
.url-guide-steps { margin: 0; padding-left: 20px; font-size: 13px; line-height: 1.9; }
.url-guide-note { margin: 10px 0 0; color: var(--text-sub); font-size: 12px; line-height: 1.6; }
kbd {
  display: inline-block; min-width: 20px; padding: 0 5px; border: 1px solid var(--border-strong); border-bottom-width: 2px;
  border-radius: 4px; background: var(--surface-muted); font: inherit; font-size: 11px; line-height: 18px; text-align: center;
}
.mock { padding: 10px; border: 1px solid var(--border); border-radius: var(--radius); background: var(--surface-muted); font-size: 12px; }
.mock-bar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
.mock-icons { display: flex; align-items: center; gap: 8px; color: var(--text-sub); }
.mock-chip { font-size: 11px; }
.mock-dots {
  padding: 0 6px; border-radius: 4px; font-weight: 700; line-height: 20px;
  background: var(--accent-soft); color: var(--accent); box-shadow: 0 0 0 2px var(--accent-ring);
}
.mock-menu { margin-left: 40px; padding: 4px; border: 1px solid var(--border); border-radius: 8px; background: var(--surface); box-shadow: var(--shadow); }
.mock-item { display: flex; align-items: center; justify-content: space-between; height: 26px; padding: 0 8px; border-radius: 5px; }
.mock-item-active { background: var(--accent-soft); color: var(--accent); font-weight: 600; box-shadow: inset 0 0 0 1px var(--accent-ring); }
.mock-key { color: var(--text-sub); font-size: 11px; font-weight: 400; }
.mock-line { display: block; height: 6px; border-radius: 3px; background: var(--border); }
.mock-w40 { width: 40%; }
.mock-w45 { width: 45%; }
.mock-w55 { width: 55%; }
.mock-w60 { width: 60%; }

/* 변환 결과 */
.docbar { display: flex; align-items: center; gap: 12px; flex: none; }
.doc-heading { display: flex; align-items: center; gap: 8px; flex: 1; min-width: 0; }
.doc-title { margin: 0; font-size: 20px; letter-spacing: -0.02em; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.doc-actions { display: flex; gap: 8px; flex: none; }

.workspace { display: grid; grid-template-columns: minmax(0, 1fr) 12px minmax(0, 1fr); flex: 1; min-height: 320px; }
/* 끄는 동안 편집기 글자가 선택되지 않게 하고, 커서 모양을 화면 어디서나 유지한다. */
.workspace.is-resizing { cursor: col-resize; user-select: none; }
.workspace.is-resizing .pane { pointer-events: none; }
.splitter { position: relative; cursor: col-resize; touch-action: none; outline: none; }
.splitter::after {
  content: ""; position: absolute; top: 50%; left: 50%; width: 4px; height: 40px; transform: translate(-50%, -50%);
  border-radius: 2px; background: var(--border-strong); transition: background 0.15s, height 0.15s;
}
.splitter:hover::after, .splitter:focus-visible::after, .is-resizing .splitter::after { height: 64px; background: var(--accent); }
.pane {
  display: flex; flex-direction: column; min-width: 0; min-height: 0; overflow: hidden;
}
.pane-head {
  display: flex; align-items: center; height: 38px; padding: 0 14px; flex: none;
  border-bottom: 1px solid var(--border); background: var(--surface-muted);
}
.pane-title { font-size: 12px; font-weight: 600; color: var(--text-sub); text-transform: uppercase; letter-spacing: 0.04em; }
.pane .html-editor { flex: 1; min-height: 0; border: none; }
.preview { flex: 1; padding: 20px 24px; overflow: auto; }
.preview .src-active { outline: 2px solid var(--accent); outline-offset: 2px; border-radius: 2px; background-color: var(--accent-soft); }

/* 이미지 목록: 하단에 두되 높이를 제한해 스크롤 없이 보이게 한다. */
.images {
  display: flex; flex-direction: column; gap: 8px; flex: none; padding: 10px 14px 12px;
}
.images-head { display: flex; align-items: center; gap: 12px; }
.images-hint { flex: 1; min-width: 0; color: var(--text-sub); font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.image-grid {
  display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 6px;
  max-height: 68px; overflow: auto; margin: 0; padding: 0; list-style: none;
}
.image-chip {
  display: flex; align-items: center; gap: 6px; height: 28px; padding: 0 8px 0 4px; min-width: 0;
  border: 1px solid var(--border); border-radius: 6px; background: var(--surface-muted); font-size: 12px;
}
.image-no {
  display: grid; place-items: center; flex: none; min-width: 20px; height: 20px; padding: 0 4px; border-radius: 4px;
  background: var(--accent); color: #fff; font-size: 11px; font-weight: 700;
}
.image-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.image-ext { flex: none; color: var(--text-sub); font-size: 11px; }
.image-insert { display: flex; align-items: center; gap: 8px; }
.image-insert textarea {
  flex: 1; min-width: 0; height: 44px; padding: 6px 10px; resize: vertical;
  border: 1px solid var(--border-strong); border-radius: var(--radius-sm);
  background: var(--bg); font: inherit; font-size: 12px; color: inherit; outline: none;
}
.image-insert textarea:focus { background: var(--surface); border-color: var(--accent); box-shadow: 0 0 0 3px var(--accent-ring); }
.image-insert-width { display: flex; align-items: center; gap: 4px; flex: none; color: var(--text-sub); font-size: 12px; }
.image-insert-width input {
  width: 64px; height: 28px; padding: 0 6px;
  border: 1px solid var(--border-strong); border-radius: var(--radius-sm); background: var(--surface); font: inherit; color: inherit;
}
.insert-warnings { padding-left: 32px; }
.insert-done { margin: 0; color: var(--success); font-size: 12px; }

@media (max-width: 900px) {
  .app { height: auto; min-height: 100vh; }
  .topbar { flex-wrap: wrap; height: auto; padding: 12px 16px; gap: 12px; }
  .url-form { flex-basis: 100%; }
  .content { padding: 12px 16px; }
  .steps { grid-template-columns: 1fr; }
  .url-guide { grid-template-columns: 1fr; }
  .docbar { flex-wrap: wrap; }
  .workspace { grid-template-columns: 1fr; }
  .pane .html-editor, .preview { height: 60vh; flex: none; }
  .images-hint { white-space: normal; }
  .image-insert { flex-wrap: wrap; }
  .image-insert textarea { flex-basis: 100%; }
}
</style>
