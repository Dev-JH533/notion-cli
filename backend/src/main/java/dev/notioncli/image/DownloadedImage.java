package dev.notioncli.image;

/**
 * 내려받은 이미지 파일 하나.
 *
 * @param bytes 파일 내용
 * @param contentType 응답의 Content-Type. 없으면 빈 문자열
 */
public record DownloadedImage(byte[] bytes, String contentType) {
}
