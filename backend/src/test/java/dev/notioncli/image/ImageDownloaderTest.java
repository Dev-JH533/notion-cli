package dev.notioncli.image;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** 실제 네트워크 없이 이미지 다운로드 동작을 확인한다. */
class ImageDownloaderTest {

	private MockRestServiceServer server;

	private ImageDownloader downloader;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		this.server = MockRestServiceServer.bindTo(builder).build();
		this.downloader = new ImageDownloader(builder);
	}

	@Test
	void returnsBytesAndContentTypeWithoutAuthorizationHeader() {
		this.server.expect(requestTo("https://s3.example.com/a.png"))
			.andExpect(request -> assertFalse(request.getHeaders().containsHeader(HttpHeaders.AUTHORIZATION),
					"이미지 서버에 Authorization 헤더를 보내면 안 된다"))
			.andRespond(withSuccess(new byte[] { 9, 8 }, MediaType.IMAGE_PNG));

		DownloadedImage image = this.downloader.download("https://s3.example.com/a.png");

		assertArrayEquals(new byte[] { 9, 8 }, image.bytes());
		assertEquals("image/png", image.contentType());
		this.server.verify();
	}

	@Test
	void forbiddenHintsAtExpiredUrl() {
		this.server.expect(requestTo("https://s3.example.com/a.png")).andRespond(withStatus(HttpStatus.FORBIDDEN));

		var ex = assertThrows(ImageDownloadException.class,
				() -> this.downloader.download("https://s3.example.com/a.png"));
		assertTrue(ex.getMessage().contains("403"), ex.getMessage());
		assertTrue(ex.getMessage().contains("만료"), ex.getMessage());
	}

	@Test
	void serverErrorAndEmptyBodyFail() {
		this.server.expect(requestTo("https://example.com/a.png")).andRespond(withStatus(HttpStatus.BAD_GATEWAY));
		this.server.expect(requestTo("https://example.com/b.png"))
			.andRespond(withSuccess(new byte[0], MediaType.IMAGE_PNG));

		assertThrows(ImageDownloadException.class, () -> this.downloader.download("https://example.com/a.png"));
		assertThrows(ImageDownloadException.class, () -> this.downloader.download("https://example.com/b.png"));
	}

	@Test
	void rejectsNonHttpUrlsWithoutRequest() {
		assertThrows(ImageDownloadException.class, () -> this.downloader.download("file:///etc/passwd"));
		assertThrows(ImageDownloadException.class, () -> this.downloader.download("not a url"));
		assertThrows(ImageDownloadException.class, () -> this.downloader.download(""));
		this.server.verify();
	}

}
