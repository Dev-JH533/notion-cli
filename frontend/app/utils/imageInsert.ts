import type { ImageRef } from '../types/convert'

/** Tistory 사진 버튼이 HTML 모드 본문에 만드는 치환자 줄에서 읽은 값 */
export interface TistoryImage {
  /** kage@…/img.png 형태의 업로드 키 */
  key: string
  /** alignCenter 같은 정렬 값 */
  align: string
}

export interface ImageSize {
  width: number
  height: number
}

export interface InsertResult {
  html: string
  /** 이미지를 넣은 박스 번호 */
  inserted: number[]
  /** 사용자에게 보여 줄 안내. 비어 있으면 문제없이 끝난 것이다. */
  warnings: string[]
}

const TOKEN = /\[##_Image\|([^|\]]+)\|([^|\]]*)\|[\s\S]*?_##\]/g

/** 붙여넣은 Tistory HTML에서 이미지 치환자를 나타난 순서대로 꺼낸다. */
export function extractTistoryImages(html: string): TistoryImage[] {
  return [...html.matchAll(TOKEN)].map(m => ({ key: m[1]!.trim(), align: m[2]!.trim() || 'alignCenter' }))
}

/**
 * 폭은 원본 폭과 최대 폭 중 작은 값, 높이는 원본 비율로 계산한다.
 * 크기를 모르면 폭만 정한다. width="100%"이면 Tistory에서 이미지가 보이지 않는다 (docs/tistory-compat.md).
 */
export function fitSize(size: ImageSize | undefined, maxWidth: number): { width: number, height?: number } {
  if (!size || size.width <= 0 || size.height <= 0) return { width: maxWidth }
  const width = Math.min(size.width, maxWidth)
  return { width, height: Math.round(size.height * width / size.width) }
}

/** 치환자 칸을 나누는 문자와 HTML 특수 문자를 캡션에서 뺀다. */
function cleanCaption(caption: string): string {
  return caption
    .replace(/[|[\]\r\n]+/g, ' ')
    .replace(/_##/g, '_')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .trim()
}

/**
 * 치환자 줄을 `<p>[##_Image|키|정렬|속성|캡션_##]</p>` 형식으로 만든다.
 * 속성은 한 칸에 공백으로 이어 쓴다. width와 height를 서로 다른 칸에 넣으면 칸 수가 늘어
 * 발행 화면에서 캡션과 크기가 사라진다 (2026-12-16 확인, docs/tistory-compat.md).
 */
export function imageLine(image: TistoryImage, size: { width: number, height?: number }, caption: string): string {
  const attrs = [`width="${size.width}"`]
  if (size.height !== undefined) attrs.push(`height="${size.height}"`)
  return `<p>[##_Image|${image.key}|${image.align}|${attrs.join(' ')}|${cleanCaption(caption)}_##]</p>`
}

function escapeRegExp(text: string): string {
  return text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

/**
 * 번호가 index인 자리표시 박스(ImageRenderer 출력)를 찾는다. 박스 div 안에는 다른 div가 없다.
 * 편집기에서 스타일을 고쳐도 찾을 수 있도록 라벨 글자만 본다.
 */
function boxPattern(index: number): RegExp {
  const label = escapeRegExp(`📷 [이미지 ${String(index).padStart(2, '0')}]`)
  const inside = '(?:(?!</?div\\b)[\\s\\S])*?'
  return new RegExp(`<div\\b[^>]*>${inside}${label}${inside}</div>`)
}

/**
 * Tistory HTML의 n번째 치환자를 n번 이미지 박스 자리에 넣는다.
 * 이미지는 번호 순서대로 올린다고 가정한다. Tistory가 파일 이름을 남기지 않아 순서 말고는 짝지을 방법이 없다.
 */
export function insertImages(
  html: string,
  tistoryHtml: string,
  images: ImageRef[],
  sizes: ReadonlyMap<number, ImageSize>,
  maxWidth: number,
): InsertResult {
  const uploaded = extractTistoryImages(tistoryHtml)
  const warnings: string[] = []
  if (uploaded.length === 0) {
    return { html, inserted: [], warnings: ['붙여넣은 내용에서 Tistory 이미지 코드를 찾지 못했습니다.'] }
  }
  const ordered = [...images].sort((a, b) => a.index - b.index)
  if (uploaded.length !== ordered.length) {
    warnings.push(`올린 이미지는 ${uploaded.length}개, 박스는 ${ordered.length}개입니다. 앞에서부터 순서대로 넣었습니다.`)
  }

  let result = html
  const inserted: number[] = []
  const notFound: number[] = []
  const noSize: number[] = []
  uploaded.slice(0, ordered.length).forEach((image, i) => {
    const ref = ordered[i]!
    const pattern = boxPattern(ref.index)
    if (!pattern.test(result)) {
      notFound.push(ref.index)
      return
    }
    const size = sizes.get(ref.index)
    if (!size) noSize.push(ref.index)
    const line = imageLine(image, fitSize(size, maxWidth), ref.caption)
    result = result.replace(pattern, () => line)
    inserted.push(ref.index)
  })

  if (notFound.length) {
    warnings.push(`편집기에서 박스를 찾지 못해 넣지 못한 이미지: ${notFound.join(', ')}번`)
  }
  if (noSize.length) {
    warnings.push(`원본 크기를 몰라 폭만 ${maxWidth}px로 넣은 이미지: ${noSize.join(', ')}번. Tistory 미리보기에서 확인하세요.`)
  }
  return { html: result, inserted, warnings }
}
