// backend api/ConvertController.ConvertResponse와 맞춘다.
export interface ImageRef {
  index: number
  fileName: string
  url: string
  external: boolean
  caption: string
}

export interface ConvertResponse {
  pageId: string
  title: string
  html: string
  images: ImageRef[]
  warnings: string[]
}

/** 백엔드 오류 응답(Spring ProblemDetail). detail은 사용자에게 보여 줄 한국어 문장이다. */
export interface ProblemDetail {
  status?: number
  detail?: string
}
