package dev.notioncli.app;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;

import dev.notioncli.convert.ImageRef;
import dev.notioncli.image.DownloadedImage;
import dev.notioncli.image.ImageDownloadException;
import dev.notioncli.image.ImageZipWriter;

class ImageZipServiceTest {

	private static final byte[] PNG_SIGNATURE = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };

	private static List<String> entryNames(byte[] zip) throws IOException {
		List<String> names = new ArrayList<>();
		try (var in = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
			ZipEntry e;
			while ((e = in.getNextEntry()) != null) {
				names.add(e.getName());
			}
		}
		return names;
	}

	@Test
	void keepsDownloadedImagesAndListsFailures() throws IOException {
		var refs = List.of(new ImageRef(1, "01_a.png", "https://s3/a.png", false, ""),
				new ImageRef(2, "02_photo", "https://ext/photo", true, ""),
				new ImageRef(3, "03_gone.png", "https://s3/gone.png", false, ""));
		Map<String, DownloadedImage> files = Map.of("https://s3/a.png",
				new DownloadedImage(new byte[] { 1 }, "image/png"), "https://ext/photo",
				new DownloadedImage(new byte[] { 2 }, "image/jpeg"));
		var service = new ImageZipService(page -> refs, url -> {
			DownloadedImage image = files.get(url);
			if (image == null) {
				throw new ImageDownloadException("HTTP 403");
			}
			return image;
		});

		var zip = service.create("page-id");

		assertEquals(3, zip.total());
		assertEquals(1, zip.missing());
		assertEquals(List.of("01_a.png", "02_photo.jpg", ImageZipWriter.MISSING_LIST), entryNames(zip.bytes()));
	}

	@Test
	void svgIsConvertedToPng() throws IOException {
		// 본문 박스 이름은 ImageRenderer가 이미 .png로 바꿔 둔다. 확장자 없는 외부 SVG는 Content-Type으로 판단한다.
		var refs = List.of(new ImageRef(1, "01_flow.png", "https://s3/flow.svg?X-Amz-Expires=3600", false, ""),
				new ImageRef(2, "02_badge", "https://ext/badge", true, ""));
		byte[] svg = """
				<svg xmlns="http://www.w3.org/2000/svg" width="10" height="10"><rect width="10" height="10"/></svg>"""
			.getBytes(StandardCharsets.UTF_8);
		var service = new ImageZipService(page -> refs,
				url -> new DownloadedImage(svg, url.contains("s3") ? "binary/octet-stream" : "image/svg+xml"));

		var zip = service.create("page-id");

		assertEquals(0, zip.missing());
		try (var in = new ZipInputStream(new ByteArrayInputStream(zip.bytes()), StandardCharsets.UTF_8)) {
			for (String expected : List.of("01_flow.png", "02_badge.png")) {
				assertEquals(expected, in.getNextEntry().getName());
				byte[] head = Arrays.copyOf(in.readAllBytes(), 8);
				assertArrayEquals(PNG_SIGNATURE, head, expected + "는 PNG여야 한다");
			}
		}
	}

	@Test
	void brokenSvgGoesToMissingList() throws IOException {
		var refs = List.of(new ImageRef(1, "01_bad.png", "https://s3/bad.svg", false, ""));
		var service = new ImageZipService(page -> refs,
				url -> new DownloadedImage("<svg".getBytes(StandardCharsets.UTF_8), "image/svg+xml"));

		var zip = service.create("page-id");

		assertEquals(1, zip.missing());
		assertEquals(List.of(ImageZipWriter.MISSING_LIST), entryNames(zip.bytes()));
	}

	@Test
	void pageWithoutImagesIsAnError() {
		var service = new ImageZipService(page -> List.of(), url -> {
			throw new AssertionError("다운로드하면 안 된다");
		});
		assertThrows(NoImagesException.class, () -> service.create("page-id"));
	}

}
