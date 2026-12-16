import { onScopeDispose, ref } from 'vue'

interface Options {
  /** 테스트용: 클립보드 쓰기를 바꿔 넣는다. 기본은 navigator.clipboard.writeText */
  writeText?: (text: string) => Promise<void>
  /** 복사됨 표시를 유지하는 시간(ms) */
  doneMs?: number
}

/** 글을 클립보드에 복사하고, 잠깐 "복사됨"을 표시한다. 실패하면 error에 안내를 남긴다. */
export function useClipboardCopy(options: Options = {}) {
  const {
    writeText = (text: string) => navigator.clipboard.writeText(text),
    doneMs = 1500,
  } = options
  const copied = ref(false)
  const error = ref('')
  let timer: ReturnType<typeof setTimeout> | undefined

  async function copy(text: string) {
    clearTimeout(timer)
    error.value = ''
    try {
      await writeText(text)
    }
    catch {
      copied.value = false
      error.value = '클립보드에 복사하지 못했습니다. 편집기에서 전체 선택(Ctrl+A) 후 직접 복사하세요.'
      return
    }
    copied.value = true
    timer = setTimeout(() => (copied.value = false), doneMs)
  }

  onScopeDispose(() => clearTimeout(timer))
  return { copied, error, copy }
}
