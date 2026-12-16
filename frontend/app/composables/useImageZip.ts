import { ref } from 'vue'
import { fetchImageZip, saveBlob, zipFileName, zipUrl } from '../utils/imageZip'
import type { ImageZip } from '../utils/imageZip'

interface Options {
  /** 테스트용: zip 요청을 바꿔 넣는다. */
  fetchZip?: (url: string) => Promise<ImageZip>
  /** 테스트용: 브라우저 저장을 바꿔 넣는다. */
  save?: (blob: Blob, fileName: string) => void
}

/** 이미지 zip 다운로드 상태. 백엔드가 페이지를 다시 조회해 새 URL로 받으므로 변환 후 시간이 지나도 받을 수 있다. */
export function useImageZip(options: Options = {}) {
  const { fetchZip = (url: string) => fetchImageZip(url), save = saveBlob } = options
  const downloading = ref(false)
  const error = ref('')
  /** 일부 이미지를 받지 못했을 때 안내 */
  const notice = ref('')

  function clear() {
    error.value = ''
    notice.value = ''
  }

  async function download(pageId: string, title: string) {
    if (downloading.value) return
    downloading.value = true
    clear()
    try {
      const { blob, missing } = await fetchZip(zipUrl(pageId))
      save(blob, zipFileName(title))
      if (missing > 0) {
        notice.value = `이미지 ${missing}개를 받지 못했습니다. zip 안의 누락된_이미지.txt에 원본 URL이 있습니다.`
      }
    }
    catch (e: unknown) {
      error.value = e instanceof Error ? e.message : 'zip을 받지 못했습니다.'
    }
    finally {
      downloading.value = false
    }
  }

  return { downloading, error, notice, download, clear }
}
