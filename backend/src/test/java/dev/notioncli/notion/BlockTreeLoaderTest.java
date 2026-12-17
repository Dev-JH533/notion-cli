package dev.notioncli.notion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.ConnectException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import dev.notioncli.notion.model.Block;
import tools.jackson.databind.json.JsonMapper;

/** Notion API 응답을 흉내 내어 블록 트리 조회 로직을 검증한다. 실제 네트워크는 쓰지 않는다. */
class BlockTreeLoaderTest {

	private static final String BASE = "https://api.notion.com/v1";

	private MockRestServiceServer server;

	private final List<Duration> sleeps = new ArrayList<>();

	private BlockTreeLoader loader;

	@BeforeEach
	void setUp() {
		this.loader = loaderWithToken("secret-token");
	}

	private BlockTreeLoader loaderWithToken(String token) {
		RestClient.Builder builder = RestClient.builder();
		this.server = MockRestServiceServer.bindTo(builder).build();
		NotionProperties props = new NotionProperties(token, BASE, "2025-09-03");
		return new BlockTreeLoader(new NotionClient(props, JsonMapper.builder().build(), builder, this.sleeps::add));
	}

	private static String children(String id, String cursor) {
		return BASE + "/blocks/" + id + "/children?page_size=100" + ((cursor != null) ? "&start_cursor=" + cursor : "");
	}

	private static String block(String id, String type, boolean hasChildren, String data) {
		return """
				{"object":"block","id":"%s","type":"%s","has_children":%s,"%s":%s}""".formatted(id, type, hasChildren,
				type, data);
	}

	private static String page(boolean hasMore, String nextCursor, String... blocks) {
		return """
				{"object":"list","results":[%s],"has_more":%s,"next_cursor":%s}""".formatted(String.join(",", blocks),
				hasMore, (nextCursor != null) ? "\"" + nextCursor + "\"" : "null");
	}

	private static final String EMPTY_PARAGRAPH = "{\"rich_text\":[],\"color\":\"default\"}";

	@Test
	void followsCursorAndLoadsChildrenRecursively() {
		this.server.expect(requestTo(children("root", null)))
			.andExpect(header("Notion-Version", "2025-09-03"))
			.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer secret-token"))
			.andRespond(withSuccess(page(true, "c2", block("p1", "paragraph", false, EMPTY_PARAGRAPH)),
					MediaType.APPLICATION_JSON));
		this.server.expect(requestTo(children("root", "c2")))
			.andRespond(withSuccess(page(false, null, block("p2", "toggle", true, EMPTY_PARAGRAPH)),
					MediaType.APPLICATION_JSON));
		this.server.expect(requestTo(children("p2", null)))
			.andRespond(withSuccess(page(false, null, block("p2-1", "paragraph", false, EMPTY_PARAGRAPH)),
					MediaType.APPLICATION_JSON));

		List<Block> blocks = this.loader.load("root");

		this.server.verify();
		assertEquals(List.of("p1", "p2"), blocks.stream().map(Block::id).toList());
		assertEquals("p2-1", blocks.get(1).children().get(0).id());
	}

	@Test
	void syncedBlockCopyReadsChildrenOfOriginal() {
		String synced = block("s1", "synced_block", true,
				"{\"synced_from\":{\"type\":\"block_id\",\"block_id\":\"orig\"}}");
		this.server.expect(requestTo(children("root", null)))
			.andRespond(withSuccess(page(false, null, synced), MediaType.APPLICATION_JSON));
		this.server.expect(requestTo(children("orig", null)))
			.andRespond(withSuccess(page(false, null, block("o1", "paragraph", false, EMPTY_PARAGRAPH)),
					MediaType.APPLICATION_JSON));

		List<Block> blocks = this.loader.load("root");

		this.server.verify();
		assertEquals("o1", blocks.get(0).children().get(0).id());
	}

	@Test
	void retriesAfterRateLimit() {
		HttpHeaders retryAfter = new HttpHeaders();
		retryAfter.add("Retry-After", "2");
		this.server.expect(requestTo(children("root", null)))
			.andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).headers(retryAfter));
		this.server.expect(requestTo(children("root", null)))
			.andRespond(withSuccess(page(false, null), MediaType.APPLICATION_JSON));

		this.loader.load("root");

		this.server.verify();
		assertEquals(List.of(Duration.ofSeconds(2)), this.sleeps);
	}

	@Test
	void givesUpAfterMaxRetries() {
		for (int i = 0; i <= NotionClient.MAX_RETRIES; i++) {
			this.server.expect(requestTo(children("root", null))).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
		}

		NotionApiException e = assertThrows(NotionApiException.class, () -> this.loader.load("root"));

		assertEquals(429, e.status());
		assertEquals(NotionClient.MAX_RETRIES, this.sleeps.size());
	}

	@Test
	void notFoundExplainsSharing() {
		this.server.expect(requestTo(children("root", null))).andRespond(withStatus(HttpStatus.NOT_FOUND));

		NotionApiException e = assertThrows(NotionApiException.class, () -> this.loader.load("root"));

		assertEquals(404, e.status());
		assertTrue(e.getMessage().contains("공유"), e.getMessage());
	}

	@Test
	void serverErrorMessageDoesNotExposeResponseBody() {
		this.server.expect(requestTo(children("root", null)))
			.andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR).body("{\"message\":\"internal secret detail\"}")
				.contentType(MediaType.APPLICATION_JSON));

		NotionApiException e = assertThrows(NotionApiException.class, () -> this.loader.load("root"));

		assertEquals(500, e.status());
		assertTrue(e.getMessage().contains("HTTP 500"), e.getMessage());
		assertFalse(e.getMessage().contains("secret"), e.getMessage());
	}

	@Test
	void connectionFailureBecomesNotionApiException() {
		this.server.expect(requestTo(children("root", null)))
			.andRespond(withException(new ConnectException("Connection refused")));

		NotionApiException e = assertThrows(NotionApiException.class, () -> this.loader.load("root"));

		assertEquals(0, e.status());
		assertTrue(e.getMessage().contains("연결하지 못했습니다"), e.getMessage());
	}

	@Test
	void unreadableResponseBecomesNotionApiException() {
		this.server.expect(requestTo(children("root", null)))
			.andRespond(withSuccess("<html>not json", MediaType.TEXT_HTML));

		NotionApiException e = assertThrows(NotionApiException.class, () -> this.loader.load("root"));

		assertEquals(0, e.status());
		assertTrue(e.getMessage().contains("응답을 읽지 못했습니다"), e.getMessage());
	}

	@Test
	void missingTokenFailsWithoutCallingApi() {
		BlockTreeLoader noToken = loaderWithToken("");

		NotionApiException e = assertThrows(NotionApiException.class, () -> noToken.load("root"));

		assertTrue(e.getMessage().contains("NOTION_TOKEN"), e.getMessage());
		this.server.verify();
	}

	@Test
	void readsPageTitle() {
		this.server.expect(requestTo(BASE + "/pages/root"))
			.andRespond(withSuccess("""
					{"properties":{"이름":{"type":"title","title":[{"plain_text":"첫 "},{"plain_text":"글"}]}}}""",
					MediaType.APPLICATION_JSON));

		assertEquals("첫 글", this.loader.loadTitle("root"));
	}

}
