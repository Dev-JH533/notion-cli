package dev.notioncli.convert;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import dev.notioncli.notion.BlockParser;
import tools.jackson.databind.json.JsonMapper;

/**
 * src/test/resources/golden/&lt;케이스&gt;/ 마다:
 * <ul>
 * <li>input.json — 블록 배열 (하위 블록은 "children"에 중첩)</li>
 * <li>expected.html — 기대 HTML</li>
 * <li>expected-meta.txt — 기대 이미지 목록과 경고</li>
 * </ul>
 * 변환 결과를 의도적으로 바꿨다면 {@code ./gradlew test -Pgolden.update=true}로 기대값을 다시 쓰고 diff를 검토한다.
 */
class GoldenFileTest {

	private static final Path ROOT = Path.of("src/test/resources/golden");

	private static final boolean UPDATE = Boolean.getBoolean("golden.update");

	private static final JsonMapper JSON = JsonMapper.builder().build();

	@TestFactory
	Stream<DynamicTest> goldenCases() throws IOException {
		List<Path> cases;
		try (Stream<Path> dirs = Files.list(ROOT)) {
			cases = dirs.filter(Files::isDirectory).sorted().toList();
		}
		return cases.stream().map(dir -> DynamicTest.dynamicTest(dir.getFileName().toString(), () -> check(dir)));
	}

	private static void check(Path dir) throws IOException {
		var blocks = BlockParser.parseList(JSON.readTree(Files.readString(dir.resolve("input.json"))));
		ConversionResult result = HtmlConverter.withDefaultRenderers().convert(blocks);
		assertGolden(dir.resolve("expected.html"), result.html());
		assertGolden(dir.resolve("expected-meta.txt"), meta(result));
	}

	private static String meta(ConversionResult r) {
		StringBuilder sb = new StringBuilder("# images\n");
		r.images()
			.forEach(i -> sb.append(i.index())
				.append(" | ")
				.append(i.fileName())
				.append(" | external=")
				.append(i.external())
				.append(" | ")
				.append(i.caption())
				.append('\n'));
		sb.append("# warnings\n");
		r.warnings().forEach(w -> sb.append(w).append('\n'));
		return sb.toString();
	}

	private static void assertGolden(Path file, String actual) throws IOException {
		if (UPDATE || !Files.exists(file)) {
			Files.writeString(file, actual, StandardCharsets.UTF_8);
			if (!UPDATE) {
				throw new AssertionError("기대값 파일이 없어 새로 만들었습니다. 내용을 검토한 뒤 다시 실행하세요: " + file);
			}
			return;
		}
		String expected = Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n");
		assertEquals(expected, actual, "golden 불일치: " + file);
	}

}
