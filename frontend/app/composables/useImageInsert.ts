import { ref } from 'vue'
import type { ImageRef } from '../types/convert'
import { insertImages } from '../utils/imageInsert'
import type { ImageSize } from '../utils/imageInsert'

export const DEFAULT_MAX_WIDTH = 700

/** 브라우저에서 이미지를 불러와 원본 크기를 읽는다. CORS가 필요 없는 img 요소를 쓴다. */
export function loadImageSize(url: string): Promise<ImageSize> {
  return new Promise((resolve, reject) => {
    const img = new Image()
    img.onload = () => resolve({ width: img.naturalWidth, height: img.naturalHeight })
    img.onerror = () => reject(new Error(`이미지를 불러오지 못했습니다: ${url}`))
    img.src = url
  })
}

interface Options {
  /** 테스트용: 이미지 크기 읽기를 바꿔 넣는다. */
  loadSize?: (url: string) => Promise<ImageSize>
}

/**
 * Tistory에 올린 이미지 코드를 자리표시 박스에 넣는 상태.
 * 노션 이미지 URL은 약 1시간 뒤 만료되므로 변환 직후 measure로 원본 크기를 미리 읽어 둔다.
 */
export function useImageInsert(options: Options = {}) {
  const { loadSize = loadImageSize } = options
  const sizes = ref(new Map<number, ImageSize>())
  const source = ref('')
  const maxWidth = ref(DEFAULT_MAX_WIDTH)
  const warnings = ref<string[]>([])
  const message = ref('')
  let generation = 0

  /** 크기를 읽는다. 실패한 이미지는 넣을 때 폭만 정한다. 새 변환이 시작되면 이전 결과는 버린다. */
  async function measure(images: ImageRef[]) {
    const current = ++generation
    sizes.value = new Map()
    const entries = await Promise.all(images.map(async (img) => {
      try {
        return [img.index, await loadSize(img.url)] as const
      }
      catch {
        return null
      }
    }))
    if (current !== generation) return
    sizes.value = new Map(entries.filter(e => e !== null))
  }

  function clear() {
    generation++
    sizes.value = new Map()
    source.value = ''
    warnings.value = []
    message.value = ''
  }

  /** html에 이미지를 넣은 결과를 돌려준다. 하나도 넣지 못하면 null. */
  function apply(html: string, images: ImageRef[]): string | null {
    const width = Number.isFinite(maxWidth.value) && maxWidth.value > 0 ? Math.round(maxWidth.value) : DEFAULT_MAX_WIDTH
    const result = insertImages(html, source.value, images, sizes.value, width)
    warnings.value = result.warnings
    if (result.inserted.length === 0) {
      message.value = ''
      return null
    }
    message.value = `이미지 ${result.inserted.length}개를 넣었습니다. HTML을 복사해 Tistory HTML 모드의 내용을 전부 바꾸세요.`
    source.value = ''
    return result.html
  }

  return { sizes, source, maxWidth, warnings, message, measure, clear, apply }
}
