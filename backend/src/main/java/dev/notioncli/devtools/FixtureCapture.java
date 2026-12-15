package dev.notioncli.devtools;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import dev.notioncli.notion.BlockTreeLoader;
import dev.notioncli.notion.NotionClient;
import dev.notioncli.notion.NotionProperties;
import dev.notioncli.notion.PageIdParser;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * 실제 노션 페이지를 golden fixture 입력으로 저장한다. Spring 없이 실행한다.
 *
 * <pre>
 * ./gradlew captureFixture -Purl=&lt;노션 URL&gt; -Pcase=&lt;케이스 이름&gt; [-PmaskText=true] [-Pforce=true]
 * </pre>
 *
 * 토큰은 환경변수 NOTION_TOKEN 또는 루트 .env에서 읽는다. 저장 후 expected 파일은 golden 테스트가 만든다.
 */
public final class FixtureCapture {

	private static final Path GOLDEN = Path.of("src/test/resources/golden");

	private FixtureCapture() {
	}

	public static void main(String[] args) throws IOException {
		List<String> list = List.of(args);
		if (list.size() < 2) {
			System.err.println("사용법: FixtureCapture <노션 URL> <케이스 이름> [--mask-text] [--force]");
			System.exit(2);
		}
		String url = list.get(0);
		String name = list.get(1);
		boolean maskText = list.contains("--mask-text");
		boolean force = list.contains("--force");

		if (!name.matches("[a-z0-9][a-z0-9-]*")) {
			fail("케이스 이름은 소문자, 숫자, '-'만 씁니다: " + name);
		}
		Path dir = GOLDEN.resolve(name);
		if (Files.exists(dir.resolve("input.json")) && !force) {
			fail("이미 있는 케이스입니다. 덮어쓰려면 -Pforce=true: " + dir);
		}

		JsonMapper json = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
		BlockTreeLoader loader = new BlockTreeLoader(new NotionClient(properties(), json));
		var tree = new FixtureSanitizer(maskText).sanitize(loader.loadRaw(PageIdParser.parse(url)));

		Files.createDirectories(dir);
		Files.writeString(dir.resolve("input.json"), json.writeValueAsString(tree).replace("\r\n", "\n") + "\n",
				StandardCharsets.UTF_8);
		System.out.println("저장했습니다: " + dir.resolve("input.json") + " (블록 " + tree.size() + "개, 최상위 기준)");
		System.out.println("확인할 것: 본문에 개인 정보가 남아 있는지 직접 읽어 보세요." + (maskText ? "" : " 본문을 가리려면 -PmaskText=true"));
		System.out.println("다음 단계: ./gradlew test 로 expected 파일을 만들고 내용을 검토하세요.");
	}

	private static NotionProperties properties() throws IOException {
		Properties app = new Properties();
		try (InputStream in = FixtureCapture.class.getResourceAsStream("/application.properties")) {
			app.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
		}
		return new NotionProperties(token(), app.getProperty("notion.base-url"), app.getProperty("notion.version"));
	}

	private static String token() throws IOException {
		String env = System.getenv("NOTION_TOKEN");
		if (env != null && !env.isBlank()) {
			return env.trim();
		}
		Path dotenv = Path.of("../.env");
		if (Files.exists(dotenv)) {
			for (String line : Files.readAllLines(dotenv, StandardCharsets.UTF_8)) {
				if (line.startsWith("NOTION_TOKEN=")) {
					return line.substring("NOTION_TOKEN=".length()).trim();
				}
			}
		}
		fail("NOTION_TOKEN이 없습니다. 루트 .env.example을 참고하세요.");
		return null;
	}

	private static void fail(String message) {
		System.err.println(message);
		System.exit(1);
	}

}
