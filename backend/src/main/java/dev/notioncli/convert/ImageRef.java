package dev.notioncli.convert;

/**
 * 본문에서 자리표시로 바꾼 이미지 하나.
 *
 * @param index 본문 표기 번호 (1부터)
 * @param fileName zip 안의 파일 이름 ("03_architecture.png")
 * @param url 원본 URL. Notion 업로드 파일이면 약 1시간 뒤 만료된다
 * @param external 노션 외부 링크 이미지 여부
 */
public record ImageRef(int index, String fileName, String url, boolean external, String caption) {
}
