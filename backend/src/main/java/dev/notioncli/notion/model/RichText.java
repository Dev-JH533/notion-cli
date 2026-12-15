package dev.notioncli.notion.model;

import java.util.ArrayList;
import java.util.List;

import tools.jackson.databind.JsonNode;

/**
 * Notion rich text 조각 하나.
 *
 * @param type text, mention, equation 중 하나
 * @param mentionType mention의 하위 종류(page, database, date, user, link_mention …). mention이
 * 아니면 빈 문자열
 * @param plainText 표시할 문자열
 * @param href 링크 URL. 없으면 null
 */
public record RichText(String type, String mentionType, String plainText, String href, Annotations annotations) {

	/** rich_text 배열 JSON을 읽는다. 노드가 없거나 배열이 아니면 빈 목록을 돌려준다. */
	public static List<RichText> listFrom(JsonNode array) {
		List<RichText> result = new ArrayList<>();
		if (array == null || !array.isArray()) {
			return result;
		}
		for (JsonNode node : array) {
			JsonNode a = node.path("annotations");
			Annotations annotations = a.isMissingNode() ? Annotations.PLAIN
					: new Annotations(a.path("bold").asBoolean(false), a.path("italic").asBoolean(false),
							a.path("strikethrough").asBoolean(false), a.path("underline").asBoolean(false),
							a.path("code").asBoolean(false), a.path("color").asString("default"));
			JsonNode href = node.path("href");
			result.add(new RichText(node.path("type").asString("text"), node.path("mention").path("type").asString(""),
					node.path("plain_text").asString(""),
					href.isNull() || href.isMissingNode() ? null : href.asString(), annotations));
		}
		return result;
	}
}
