package dev.notioncli.notion;

import java.util.ArrayList;
import java.util.List;

import dev.notioncli.notion.model.Block;
import tools.jackson.databind.JsonNode;

/**
 * Notion 블록 JSON을 {@link Block}으로 바꾼다.
 *
 * <p>
 * 블록 JSON에 "children" 배열이 들어 있으면 하위 블록으로 함께 읽는다. API 응답에는 이 필드가 없고,
 * {@link BlockTreeLoader}와 테스트 fixture가 이 형식을 쓴다.
 */
public final class BlockParser {

	private BlockParser() {
	}

	public static Block parse(JsonNode node) {
		String type = node.path("type").asString();
		return new Block(node.path("id").asString(""), type, node.path("has_children").asBoolean(false),
				node.path(type), parseList(node.path("children")));
	}

	public static List<Block> parseList(JsonNode array) {
		List<Block> blocks = new ArrayList<>();
		if (array != null && array.isArray()) {
			for (JsonNode child : array) {
				blocks.add(parse(child));
			}
		}
		return blocks;
	}

}
