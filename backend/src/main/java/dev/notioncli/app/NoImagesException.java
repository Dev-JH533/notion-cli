package dev.notioncli.app;

/** zip을 요청했는데 페이지에 이미지가 하나도 없을 때. */
public class NoImagesException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public NoImagesException() {
		super("이 페이지에는 이미지가 없습니다.");
	}

}
