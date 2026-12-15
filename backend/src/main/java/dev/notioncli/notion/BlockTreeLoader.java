package dev.notioncli.notion;

import java.util.List;

import org.springframework.stereotype.Component;

import dev.notioncli.notion.model.Block;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * 페이지의 블록 트리 전체를 재귀로 조회한다.
 *
 * <p>
 * 먼저 Notion 응답 JSON에 하위 블록을 "children" 배열로 끼워 넣은 원본 트리를 만들고 ({@link #loadRaw}), 그것을
 * {@link BlockParser}로 읽는다. golden fixture도 같은 원본 트리 형식이라서 테스트 입력과 실제 변환 입력이 같은 경로를 탄다.
 */
@Component
public class BlockTreeLoader {

	private final NotionClient client;

	public BlockTreeLoader(NotionClient client) {
		this.client = client;
	}

	public List<Block> load(String pageOrBlockId) {
		return BlockParser.parseList(loadRaw(pageOrBlockId));
	}

	/** 하위 블록을 "children"으로 중첩한 원본 블록 JSON 배열. */
	public ArrayNode loadRaw(String pageOrBlockId) {
		ArrayNode blocks = JsonNodeFactory.instance.arrayNode();
		String cursor = null;
		do {
			JsonNode page = client.retrieveBlockChildren(pageOrBlockId, cursor);
			for (JsonNode node : page.path("results")) {
				if (node instanceof ObjectNode block) {
					if (block.path("has_children").asBoolean(false)) {
						block.set("children", loadRaw(childrenSource(block)));
					}
					blocks.add(block);
				}
			}
			cursor = page.path("has_more").asBoolean(false) ? page.path("next_cursor").asString() : null;
		}
		while (cursor != null);
		return blocks;
	}

	/** 동기화 블록 사본은 원본 블록의 하위 블록을 읽어야 내용이 나온다. */
	private static String childrenSource(JsonNode block) {
		String id = block.path("id").asString();
		if ("synced_block".equals(block.path("type").asString())) {
			JsonNode from = block.path("synced_block").path("synced_from").path("block_id");
			if (!from.isMissingNode() && !from.isNull()) {
				return from.asString();
			}
		}
		return id;
	}

	public String loadTitle(String pageId) {
		for (JsonNode property : client.retrievePage(pageId).path("properties")) {
			if ("title".equals(property.path("type").asString())) {
				StringBuilder title = new StringBuilder();
				for (JsonNode t : property.path("title")) {
					title.append(t.path("plain_text").asString(""));
				}
				return title.toString();
			}
		}
		return "";
	}

}
