package dev.notioncli.notion;

/** Notion API 호출 실패. status는 Notion이 돌려준 HTTP 상태 코드이며, 연결 실패 등은 0이다. */
public class NotionApiException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final int status;

	public NotionApiException(int status, String message) {
		super(message);
		this.status = status;
	}

	public int status() {
		return status;
	}

}
