package dev.notioncli.devtools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;

class FixtureSanitizerTest {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private static final String RAW = """
			[{"object":"block","id":"aaaa-1111","type":"paragraph","has_children":true,
			  "created_time":"2026-12-01T00:00:00.000Z","created_by":{"object":"user","id":"u-123"},
			  "parent":{"type":"page_id","page_id":"page-1"},
			  "paragraph":{"color":"default","rich_text":[
			    {"type":"text","text":{"content":"비밀 내용","link":{"url":"https://private.example/x"}},
			     "plain_text":"비밀 내용","href":"https://private.example/x","annotations":{"bold":false}},
			    {"type":"mention","mention":{"type":"user","user":{"object":"user","id":"u-123","name":"홍길동"}},
			     "plain_text":"@홍길동","href":null}]},
			  "children":[
			    {"object":"block","id":"bbbb-2222","type":"image","has_children":false,
			     "image":{"type":"file","caption":[],"file":{
			       "url":"https://prod-files-secure.s3.us-west-2.amazonaws.com/ws/f/photo.png?X-Amz-Signature=abc",
			       "expiry_time":"2026-12-15T10:00:00.000Z"}}},
			    {"object":"block","id":"cccc-3333","type":"synced_block","has_children":false,
			     "synced_block":{"synced_from":{"type":"block_id","block_id":"aaaa-1111"}}}
			  ]}]""";

	@Test
	void removesPersonalAndExpiringValues() {
		String out = sanitize(false);

		assertFalse(out.contains("u-123"), out);
		assertFalse(out.contains("홍길동"), out);
		assertFalse(out.contains("X-Amz"), out);
		assertFalse(out.contains("created_time"), out);
		assertFalse(out.contains("page-1"), out);
		assertFalse(out.contains("aaaa-1111"), out);
	}

	@Test
	void renumbersIdsAndKeepsSyncedReference() throws Exception {
		ArrayNode tree = new FixtureSanitizer(false).sanitize((ArrayNode) JSON.readTree(RAW));

		assertEquals("b1", tree.get(0).path("id").asString());
		assertEquals("b2", tree.get(0).path("children").get(0).path("id").asString());
		assertEquals("b1",
				tree.get(0)
					.path("children")
					.get(1)
					.path("synced_block")
					.path("synced_from")
					.path("block_id")
					.asString());
		assertEquals("https://files.example/photo.png",
				tree.get(0).path("children").get(0).path("image").path("file").path("url").asString());
	}

	@Test
	void keepsTextUnlessMasked() {
		assertEquals(true, sanitize(false).contains("비밀 내용"));

		String masked = sanitize(true);
		assertFalse(masked.contains("비밀"), masked);
		assertFalse(masked.contains("private.example"), masked);
		assertEquals(true, masked.contains("가가 가가"), masked);
	}

	@Test
	void isDeterministic() {
		assertEquals(sanitize(true), sanitize(true));
	}

	private static String sanitize(boolean mask) {
		return JSON.writeValueAsString(new FixtureSanitizer(mask).sanitize((ArrayNode) JSON.readTree(RAW)));
	}

}
