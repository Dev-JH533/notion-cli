package dev.notioncli.image;

import java.net.URI;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * 이미지 URL에서 파일을 내려받는다(docs/decisions/0005).
 *
 * <p>
 * Notion API용 {@code NotionClient}와 다른 클라이언트를 쓴다. 이미지는 S3나 외부 서버에 있으므로 Notion 토큰을 보내면 안
 * 된다.
 */
@Component
public class ImageDownloader {

	static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

	static final Duration READ_TIMEOUT = Duration.ofSeconds(30);

	private final RestClient restClient;

	@Autowired
	public ImageDownloader() {
		this(RestClient.builder().requestFactory(requestFactory()));
	}

	/** 테스트용: MockRestServiceServer를 묶은 builder를 넣는다. */
	ImageDownloader(RestClient.Builder builder) {
		this.restClient = builder.build();
	}

	private static SimpleClientHttpRequestFactory requestFactory() {
		var factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(CONNECT_TIMEOUT);
		factory.setReadTimeout(READ_TIMEOUT);
		return factory;
	}

	public DownloadedImage download(String url) {
		URI uri = toUri(url);
		try {
			ResponseEntity<byte[]> response = this.restClient.get().uri(uri).retrieve().toEntity(byte[].class);
			byte[] body = response.getBody();
			if (body == null || body.length == 0) {
				throw new ImageDownloadException("응답 내용이 비어 있습니다.");
			}
			MediaType type = response.getHeaders().getContentType();
			return new DownloadedImage(body, (type != null) ? type.getType() + "/" + type.getSubtype() : "");
		}
		catch (RestClientResponseException ex) {
			String hint = (ex.getStatusCode().value() == 403) ? " (노션 파일 URL이 만료되었을 수 있습니다)" : "";
			throw new ImageDownloadException("HTTP " + ex.getStatusCode().value() + hint);
		}
		catch (RestClientException ex) {
			throw new ImageDownloadException("연결 실패: " + ex.getMessage());
		}
	}

	private static URI toUri(String url) {
		URI uri;
		try {
			uri = URI.create(url);
		}
		catch (IllegalArgumentException | NullPointerException ex) {
			throw new ImageDownloadException("URL 형식이 올바르지 않습니다.");
		}
		String scheme = uri.getScheme();
		if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
			throw new ImageDownloadException("http(s) URL만 받을 수 있습니다.");
		}
		return uri;
	}

}
