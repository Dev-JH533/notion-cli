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
