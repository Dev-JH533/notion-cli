package dev.notioncli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import dev.notioncli.convert.HtmlConverter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 문서와 코드가 어긋나지 않았는지 검사한다. 실패하면 문서나 golden 케이스를 먼저 고친다. */
class DocsConsistencyTest {

	private static final Path BLOCK_MAPPING = Path.of("../docs/block-mapping.md");

	private static final Path GOLDEN = Path.of("src/test/resources/golden");

	private static final Pattern ROW = Pattern
		.compile("^\\|\\s*(`[a-z0-9_]+`(?:\\s*,\\s*`[a-z0-9_]+`)*)\\s*\\|[^|]*\\|\\s*(\\S+)\\s*\\|");

	private static final Pattern TYPE = Pattern.compile("`([a-z0-9_]+)`");

	private final Set<String> registered = new TreeSet<>(HtmlConverter.withDefaultRenderers().supportedTypes());

	@Test
	void blockMappingDoneListMatchesRegisteredRenderers() throws IOException {
		Set<String> done = new TreeSet<>();
		for (String line : Files.readAllLines(BLOCK_MAPPING, StandardCharsets.UTF_8)) {
			Matcher row = ROW.matcher(line);
			if (row.find() && row.group(2).equals("✅")) {
				Matcher type = TYPE.matcher(row.group(1));
				while (type.find()) {
					done.add(type.group(1));
				}
			}
		}
		assertEquals(this.registered, done,
				"docs/block-mapping.md의 ✅ 목록과 HtmlConverter.withDefaultRenderers()에 등록된 type이 다릅니다");
	}

	@Test
	void everyRegisteredTypeHasGoldenCase() throws IOException {
		Set<String> covered = new TreeSet<>();
		JsonMapper json = JsonMapper.builder().build();
		try (Stream<Path> dirs = Files.list(GOLDEN)) {
			for (Path dir : dirs.filter(Files::isDirectory).toList()) {
				collectTypes(json.readTree(Files.readString(dir.resolve("input.json"))), covered);
			}
		}
		Set<String> missing = new TreeSet<>(this.registered);
		missing.removeAll(covered);
		assertTrue(missing.isEmpty(), "golden 케이스가 없는 블록 type: " + missing);
	}

	private static void collectTypes(JsonNode blocks, Set<String> out) {
		for (JsonNode block : blocks) {
			out.add(block.path("type").asString());
			collectTypes(block.path("children"), out);
		}
	}

}
