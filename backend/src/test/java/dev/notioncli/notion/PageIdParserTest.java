package dev.notioncli.notion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PageIdParserTest {

	private static final String ID = "1a2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d";

	@ParameterizedTest
	@ValueSource(strings = { "https://www.notion.so/workspace/My-Page-1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d",
			"https://www.notion.so/My-Page-1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d?pvs=4",
			"https://www.notion.so/1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d#ffffffffffffffffffffffffffffffff",
			"https://myspace.notion.site/Title-1A2B3C4D5E6F7A8B9C0D1E2F3A4B5C6D",
			"1a2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d", "  1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d  " })
	void extractsPageId(String input) {
		assertEquals(ID, PageIdParser.parse(input));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "https://www.notion.so/no-id-here" })
	void rejectsInvalid(String input) {
		assertThrows(IllegalArgumentException.class, () -> PageIdParser.parse(input));
	}

}
