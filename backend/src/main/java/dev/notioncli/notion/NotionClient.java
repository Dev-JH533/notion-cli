package dev.notioncli.notion;

import java.net.URI;
import java.time.Duration;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Notion REST API 호출. 응답 JSON을 그대로 돌려주고 해석은 호출하는 쪽이 한다.
 *
 * <p>
 * 429(rate limit) 응답은 Retry-After만큼 기다린 뒤 최대 {@value #MAX_RETRIES}번 다시 시도한다.
 */
@Component
public class NotionClient {

	static final int MAX_RETRIES = 3;

	private final NotionProperties properties;

	private final RestClient restClient;

	private final JsonMapper jsonMapper;

	private final Sleeper sleeper;

	@FunctionalInterface
	interface Sleeper {

		void sleep(Duration duration) throws InterruptedException;

	}

	@Autowired
	public NotionClient(NotionProperties properties, JsonMapper jsonMapper) {
		this(properties, jsonMapper, RestClient.builder(), Thread::sleep);
	}

	/** 테스트용: MockRestServiceServer를 묶은 builder와 실제로 잠들지 않는 sleeper를 넣는다. */
	NotionClient(NotionProperties properties, JsonMapper jsonMapper, RestClient.Builder builder, Sleeper sleeper) {
		this.properties = properties;
		this.jsonMapper = jsonMapper;
		this.sleeper = sleeper;
		this.restClient = builder.baseUrl(properties.baseUrl())
			.defaultHeader("Notion-Version", properties.version())
			.build();
	}

	public JsonNode retrievePage(String pageId) {
		return get(uri -> uri.path("/pages/{id}").build(pageId));
	}

	/** 블록의 하위 블록 한 페이지(최대 100개)를 가져온다. cursor가 null이면 첫 페이지다. */
	public JsonNode retrieveBlockChildren(String blockId, String cursor) {
		return get(uri -> {
			UriBuilder b = uri.path("/blocks/{id}/children").queryParam("page_size", 100);
			if (cursor != null) {
				b.queryParam("start_cursor", cursor);
			}
			return b.build(blockId);
		});
	}

	private JsonNode get(Function<UriBuilder, URI> uriFunction) {
		if (properties.token() == null || properties.token().isBlank()) {
			throw new NotionApiException(0, "NOTION_TOKEN이 설정되지 않았습니다. 루트 .env.example을 참고하세요.");
		}
		for (int attempt = 0;; attempt++) {
			try {
				String body = restClient.get()
					.uri(uriFunction)
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.token())
					.retrieve()
					.body(String.class);
				return jsonMapper.readTree(body);
			}
			catch (RestClientResponseException e) {
				if (e.getStatusCode().isSameCodeAs(HttpStatusCode.valueOf(429)) && attempt < MAX_RETRIES) {
					sleep(retryAfter(e));
					continue;
				}
				throw new NotionApiException(e.getStatusCode().value(), describe(e));
			}
		}
	}

	private static Duration retryAfter(RestClientResponseException e) {
		String value = e.getResponseHeaders() == null ? null : e.getResponseHeaders().getFirst("Retry-After");
		try {
			return Duration.ofSeconds(value == null ? 1 : Long.parseLong(value.trim()));
		}
		catch (NumberFormatException ex) {
			return Duration.ofSeconds(1);
		}
	}

	private static String describe(RestClientResponseException e) {
		return switch (e.getStatusCode().value()) {
			case 401 -> "Notion 토큰이 올바르지 않습니다.";
			case 404 -> "페이지를 찾지 못했습니다. 페이지가 integration에 공유되어 있는지 확인하세요.";
			default -> "Notion API 오류 " + e.getStatusCode().value() + ": " + e.getResponseBodyAsString();
		};
	}

	private void sleep(Duration d) {
		try {
			sleeper.sleep(d);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new NotionApiException(0, "Notion API 재시도 대기 중 중단되었습니다.");
		}
	}

}
