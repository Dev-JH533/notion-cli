package dev.notioncli.notion.model;

import java.util.List;

import tools.jackson.databind.JsonNode;

/**
 * Notion 블록 하나와 그 하위 블록.
 *
 * @param type Notion 블록 유형 (paragraph, heading_1, image ...)
 * @param data 블록 JSON에서 유형 이름 키 아래의 객체 (예: block["paragraph"])
 * @param children 이미 조회해 둔 하위 블록. 하위가 없으면 빈 목록
 */
public record Block(String id, String type, boolean hasChildren, JsonNode data, List<Block> children) {

	public Block {
		children = children == null ? List.of() : List.copyOf(children);
	}

	public List<RichText> richText() {
		return RichText.listFrom(data.path("rich_text"));
	}

	public List<RichText> caption() {
		return RichText.listFrom(data.path("caption"));
	}
}
