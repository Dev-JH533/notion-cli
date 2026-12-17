package dev.notioncli.notion;

import java.net.URI;
import java.time.Duration;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Notion REST API 호출. 응답 JSON을 그대로 돌려주고 해석은 호출하는 쪽이 한다.
 *
 * <p>
 * 429(rate limit) 응답은 Retry-After만큼 기다린 뒤 최대 {@value #MAX_RETRIES}번 다시 시도한다.
 *
 * <p>
 * 실패는 모두 {@link NotionApiException}으로 바꾼다. 오류 응답은 Notion이 준 상태 코드를, 연결 실패와 응답 해석 실패는 0을
 * status로 쓴다. 메시지는 화면에 그대로 뜨므로 Notion 응답 원문을 넣지 않는다(docs/backend-conventions.md 예외 처리
 * 3번).
 */
@Component
public class NotionClient {

	static final int MAX_RETRIES = 3;

	private static final String UNREADABLE_RESPONSE = "Notion 응답을 읽지 못했습니다. 잠시 뒤 다시 시도하세요.";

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
			String body;
			try {
				body = restClient.get()
					.uri(uriFunction)
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.token())
					.retrieve()
					.body(String.class);
			}
			catch (RestClientResponseException e) {
				if (e.getStatusCode().isSameCodeAs(HttpStatusCode.valueOf(429)) && attempt < MAX_RETRIES) {
					sleep(retryAfter(e));
					continue;
				}
				throw new NotionApiException(e.getStatusCode().value(), describe(e.getStatusCode().value()));
			}
			catch (RestClientException e) {
				// 연결 거부, 시간 초과, DNS 실패처럼 응답을 받지 못한 경우
				throw new NotionApiException(0, "Notion에 연결하지 못했습니다. 인터넷 연결을 확인하세요.");
			}
			return parse(body);
		}
	}

	private JsonNode parse(String body) {
		if (body == null || body.isBlank()) {
			throw new NotionApiException(0, UNREADABLE_RESPONSE);
		}
		try {
			return jsonMapper.readTree(body);
		}
		catch (JacksonException e) {
			throw new NotionApiException(0, UNREADABLE_RESPONSE);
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

	private static String describe(int status) {
		return switch (status) {
			case 401 -> "Notion 토큰이 올바르지 않습니다.";
			case 403 -> "integration에 이 페이지를 읽을 권한이 없습니다. 연결 설정의 콘텐츠 읽기 권한을 확인하세요.";
			case 404 -> "페이지를 찾지 못했습니다. 페이지가 integration에 공유되어 있는지 확인하세요.";
			case 429 -> "Notion 요청이 너무 많아 거절되었습니다. 잠시 뒤 다시 시도하세요.";
			default -> (status >= 500) ? "Notion 서버에 문제가 있습니다 (HTTP " + status + "). 잠시 뒤 다시 시도하세요."
					: "Notion API가 요청을 거절했습니다 (HTTP " + status + ").";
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
