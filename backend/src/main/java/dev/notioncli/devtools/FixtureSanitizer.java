package dev.notioncli.devtools;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * 실제 Notion 응답 트리를 golden fixture로 저장하기 전에 개인 정보와 만료되는 값을 지운다.
 *
 * <ul>
 * <li>작성자, 시각, 부모 정보 같은 변환에 쓰지 않는 메타 필드를 지운다.</li>
 * <li>블록 ID를 등장 순서대로 b1, b2 …로 바꾼다. synced_from 참조도 함께 바꾼다.</li>
 * <li>업로드 파일 URL(서명 포함)을 {@code https://files.example/<파일명>}으로 바꾼다.</li>
 * <li>사용자 멘션을 "@사용자"로 바꾼다.</li>
 * <li>maskText면 본문 글자를 같은 길이의 "가"로 바꾸고 링크를 example.com으로 바꾼다.</li>
 * </ul>
 * 입력 노드를 직접 수정한다. 같은 입력이면 항상 같은 결과를 낸다.
 */
public final class FixtureSanitizer {

	static final Set<String> DROPPED_KEYS = Set.of("created_by", "last_edited_by", "created_time", "last_edited_time",
			"parent", "request_id", "expiry_time", "archived", "in_trash", "object");

	private final boolean maskText;

	private final Map<String, String> idMap = new HashMap<>();

	public FixtureSanitizer(boolean maskText) {
		this.maskText = maskText;
	}

	public ArrayNode sanitize(ArrayNode blocks) {
		assignIds(blocks);
		visit(blocks);
		return blocks;
	}

	private void assignIds(JsonNode blocks) {
		for (JsonNode block : blocks) {
			idMap.putIfAbsent(block.path("id").asString(""), "b" + (idMap.size() + 1));
			assignIds(block.path("children"));
		}
	}

	private void visit(JsonNode node) {
		if (node instanceof ArrayNode array) {
			array.forEach(this::visit);
			return;
		}
		if (!(node instanceof ObjectNode obj)) {
			return;
		}
		obj.remove(List.copyOf(DROPPED_KEYS));
		replaceId(obj, "id");
		replaceId(obj, "block_id");
		if (isUploadedFile(obj)) {
			obj.put("url", "https://files.example/" + fileName(obj.path("url").asString()));
		}
		if ("mention".equals(obj.path("type").asString())
				&& "user".equals(obj.path("mention").path("type").asString())) {
			obj.put("plain_text", "@사용자");
			((ObjectNode) obj.path("mention")).putObject("user").put("id", "user");
		}
		if (maskText) {
			mask(obj, "plain_text");
			mask(obj, "content");
			if (obj.has("href") && !obj.path("href").isNull()) {
				obj.put("href", "https://example.com/");
			}
			if (obj.has("link") && obj.path("link").has("url")) {
				((ObjectNode) obj.path("link")).put("url", "https://example.com/");
			}
		}
		for (String key : List.copyOf(obj.propertyNames())) {
			visit(obj.get(key));
		}
	}

	private void replaceId(ObjectNode obj, String key) {
		JsonNode value = obj.path(key);
		if (value.isString()) {
			obj.put(key, idMap.getOrDefault(value.asString(), "external"));
		}
	}

	/** {"url": ..., "expiry_time": ...} 형태이거나 서명된 S3 URL이면 업로드 파일로 본다. */
	private static boolean isUploadedFile(ObjectNode obj) {
		String url = obj.path("url").asString("");
		return url.contains("X-Amz-") || url.contains("amazonaws.com") || url.contains("secure.notion-static.com")
				|| obj.has("expiry_time");
	}

	private static String fileName(String url) {
		try {
			String path = URI.create(url).getPath();
			String name = path.substring(path.lastIndexOf('/') + 1);
			return name.isBlank() ? "file" : name;
		}
		catch (IllegalArgumentException | NullPointerException e) {
			return "file";
		}
	}

	private static void mask(ObjectNode obj, String key) {
		JsonNode value = obj.path(key);
		if (value.isString()) {
			StringBuilder sb = new StringBuilder();
			value.asString()
				.codePoints()
				.forEach(c -> sb.append(Character.isWhitespace(c) ? Character.toString(c) : "가"));
			obj.put(key, sb.toString());
		}
	}

}
