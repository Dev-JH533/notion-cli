package dev.notioncli.convert;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import dev.notioncli.notion.BlockParser;
import tools.jackson.databind.json.JsonMapper;

class HtmlFormatterTest {

	private static final Path GOLDEN = Path.of("src/test/resources/golden");

	private static final Pattern PRE = Pattern.compile("(?s)<pre\\b.*?</pre>");

	@Test
	void indentsNestedBlocks() {
		String html = "<div style=\"a\"><table><tr><th>머리</th><td>값</td></tr></table></div>\n";
		assertEquals("""
				<div style="a">
				  <table>
				    <tr>
				      <th>머리</th>
				      <td>값</td>
				    </tr>
				  </table>
				</div>
				""", HtmlFormatter.format(html));
	}

	@Test
	void keepsInlineRunOnOneLine() {
		String html = "<div><span>💡</span>앞 <strong>굵게</strong> 뒤\n<div>안쪽</div></div>\n";
		assertEquals("""
				<div>
				  <span>💡</span>앞 <strong>굵게</strong> 뒤
				  <div>안쪽</div>
				</div>
				""", HtmlFormatter.format(html));
	}

	@Test
	void leavesPreContentUntouched() {
		String pre = "<pre><code>a\n  <span>b</span>\n</code></pre>";
		String html = "<div><div>bash</div>" + pre + "</div>\n";
		assertEquals("<div>\n  <div>bash</div>\n  " + pre + "\n</div>\n", HtmlFormatter.format(html));
	}

	@Test
	void keepsVoidBlockElementsOnTheirOwnLine() {
		assertEquals("<p>a</p>\n<hr>\n<p>b<br>c</p>\n", HtmlFormatter.format("<p>a</p>\n<hr>\n<p>b<br>c</p>\n"));
	}

	@Test
	void emptyInputStaysEmpty() {
		assertEquals("", HtmlFormatter.format(""));
	}

	/**
	 * 모든 golden 케이스에서 정리 전과 후의 차이가 블록 경계의 줄바꿈과 들여쓰기뿐인지 확인한다. 정리는 화면 모양을 바꾸면 안 된다.
	 */
	@TestFactory
	Stream<DynamicTest> onlyWhitespaceChangesInGoldenCases() throws IOException {
		List<Path> cases;
		try (Stream<Path> dirs = Files.list(GOLDEN)) {
			cases = dirs.filter(Files::isDirectory).sorted().toList();
		}
		JsonMapper json = JsonMapper.builder().build();
		return cases.stream().map(dir -> DynamicTest.dynamicTest(dir.getFileName().toString(), () -> {
			var blocks = BlockParser.parseList(json.readTree(Files.readString(dir.resolve("input.json"))));
			HtmlConverter converter = HtmlConverter.withDefaultRenderers();
			String raw = converter.renderBlocks(blocks, new RenderContext(converter));
			String formatted = HtmlFormatter.format(raw);

			assertEquals(preBlocks(raw), preBlocks(formatted), "<pre> 안의 내용이 바뀌었습니다");
			assertEquals(withoutLineBreaks(raw), withoutLineBreaks(formatted), "줄바꿈과 들여쓰기 말고 다른 것이 바뀌었습니다");
			assertEquals(formatted, HtmlFormatter.format(formatted), "한 번 더 정리하면 결과가 달라집니다");
		}));
	}

	private static List<String> preBlocks(String html) {
		return PRE.matcher(html).results().map(r -> r.group()).toList();
	}

	/**
	 * pre 밖에서 줄바꿈과 그 뒤의 들여쓰기를 지운다. 변환 출력은 글자 안의 줄바꿈을 &lt;br&gt;로 쓰므로 남는 줄바꿈은 모두 구조용이다.
	 */
	private static String withoutLineBreaks(String html) {
		return PRE.matcher(html).replaceAll("<pre/>").replaceAll("\n *", "");
	}

}
