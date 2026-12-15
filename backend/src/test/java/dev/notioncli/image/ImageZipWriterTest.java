package dev.notioncli.image;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;

class ImageZipWriterTest {

	private static byte[] zip(List<ImageZipWriter.Item> items, List<ImageZipWriter.Missing> missing)
			throws IOException {
		var out = new ByteArrayOutputStream();
		ImageZipWriter.write(items, missing, out);
		return out.toByteArray();
	}

	/** zip 항목 이름 → 내용. 순서를 유지한다. */
	private static Map<String, byte[]> entries(byte[] zip) throws IOException {
		Map<String, byte[]> result = new LinkedHashMap<>();
		try (var in = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
			ZipEntry e;
			while ((e = in.getNextEntry()) != null) {
				result.put(e.getName(), in.readAllBytes());
			}
		}
		return result;
	}

	@Test
	void writesItemsInGivenOrderWithKoreanNames() throws IOException {
		byte[] zip = zip(List.of(new ImageZipWriter.Item("01_구조도.png", new byte[] { 1, 2 }),
				new ImageZipWriter.Item("02_b.jpg", new byte[] { 3 })), List.of());

		Map<String, byte[]> entries = entries(zip);
		assertEquals(List.of("01_구조도.png", "02_b.jpg"), List.copyOf(entries.keySet()));
		assertArrayEquals(new byte[] { 1, 2 }, entries.get("01_구조도.png"));
		assertArrayEquals(new byte[] { 3 }, entries.get("02_b.jpg"));
	}

	@Test
	void addsMissingListOnlyWhenSomethingFailed() throws IOException {
		var item = new ImageZipWriter.Item("01_a.png", new byte[] { 1 });
		assertEquals(List.of("01_a.png"), List.copyOf(entries(zip(List.of(item), List.of())).keySet()));

		byte[] zip = zip(List.of(item),
				List.of(new ImageZipWriter.Missing("02_b.png", "https://example.com/b.png", "HTTP 404")));
		Map<String, byte[]> entries = entries(zip);
		assertEquals(List.of("01_a.png", ImageZipWriter.MISSING_LIST), List.copyOf(entries.keySet()));
		String list = new String(entries.get(ImageZipWriter.MISSING_LIST), StandardCharsets.UTF_8);
		assertTrue(list.contains("02_b.png"), list);
		assertTrue(list.contains("HTTP 404"), list);
		assertTrue(list.contains("https://example.com/b.png"), list);
	}

	@Test
	void sameInputGivesSameBytes() throws IOException {
		var items = List.of(new ImageZipWriter.Item("01_a.png", new byte[] { 1, 2, 3 }));
		byte[] first = zip(items, List.of());
		byte[] second = zip(items, List.of());
		assertArrayEquals(first, second);
	}

	@Test
	void addsExtensionFromContentTypeOnlyWhenMissing() {
		assertEquals("01_photo.jpg", ImageZipWriter.withExtension("01_photo", "image/jpeg"));
		assertEquals("01_photo.webp", ImageZipWriter.withExtension("01_photo", "IMAGE/WEBP"));
		assertEquals("01_a.png", ImageZipWriter.withExtension("01_a.png", "image/jpeg"));
		assertEquals("01_photo", ImageZipWriter.withExtension("01_photo", "application/octet-stream"));
		assertEquals("01_photo", ImageZipWriter.withExtension("01_photo", ""));
	}

}
