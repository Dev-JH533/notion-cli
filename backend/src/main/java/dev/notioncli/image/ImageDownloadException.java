package dev.notioncli.image;

/** 이미지 하나를 내려받지 못했을 때. 메시지는 zip 안 누락 목록에 그대로 적힌다. */
public class ImageDownloadException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public ImageDownloadException(String message) {
		super(message);
	}

}
