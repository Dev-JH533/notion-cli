import { ref } from 'vue'
import type { ConvertResponse } from '../types/convert'
import { fetchConversion } from '../utils/convert'

interface Options {
  /** 테스트용: 백엔드 호출을 바꿔 넣는다. */
  fetchConversion?: (pageUrl: string) => Promise<ConvertResponse>
}

/** 노션 페이지 변환 요청 상태. 실패해도 이전 결과는 그대로 둔다. */
export function useConvert(options: Options = {}) {
  const { fetchConversion: request = (url: string) => fetchConversion(url) } = options
  const loading = ref(false)
  const error = ref('')
  const result = ref<ConvertResponse | null>(null)

  /** 변환을 요청한다. 성공하면 결과를, 실패하면 null을 돌려주고 error에 이유를 남긴다. */
  async function convert(pageUrl: string): Promise<ConvertResponse | null> {
    loading.value = true
    error.value = ''
    try {
      const response = await request(pageUrl)
      result.value = response
      return response
    }
    catch (e: unknown) {
      error.value = e instanceof Error ? e.message : '변환에 실패했습니다.'
      return null
    }
    finally {
      loading.value = false
    }
  }

  return { loading, error, result, convert }
}
