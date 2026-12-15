package dev.notioncli.image;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

class SvgRasterizerTest {

	private static final String DIAGRAM = """
			<svg xmlns="http://www.w3.org/2000/svg" width="200" height="100" viewBox="0 0 200 100">
			  <rect x="0" y="0" width="200" height="100" fill="#ffffff"/>
			  <rect x="10" y="10" width="80" height="40" fill="#2383e2"/>
			  <text x="100" y="80" font-family="sans-serif" font-size="16">컨텍스트</text>
			</svg>
			""";

	private static BufferedImage read(byte[] png) throws IOException {
		return ImageIO.read(new ByteArrayInputStream(png));
	}

	private static byte[] bytes(String s) {
		return s.getBytes(StandardCharsets.UTF_8);
	}

	@Test
	void rendersAtTwiceTheSvgSize() throws IOException {
		BufferedImage image = read(SvgRasterizer.toPng(bytes(DIAGRAM)));

		assertEquals(400, image.getWidth());
		assertEquals(200, image.getHeight());
		// 파란 사각형(10,10~90,50)이 2배 위치에 그려진다.
		assertEquals(0xFF2383E2, image.getRGB(100, 60));
		assertEquals(0xFFFFFFFF, image.getRGB(390, 20));
	}

	@Test
	void sizeComesFromViewBoxWhenWidthAndHeightAreMissing() throws IOException {
		String svg = """
				<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 30 10"><rect width="30" height="10"/></svg>""";
		BufferedImage image = read(SvgRasterizer.toPng(bytes(svg)));
		assertEquals(60, image.getWidth());
		assertEquals(20, image.getHeight());
	}

	@Test
	void largeSvgIsCappedAtMaxSide() throws IOException {
		String svg = """
				<svg xmlns="http://www.w3.org/2000/svg" width="5000" height="1000"><rect width="5000" height="1000"/></svg>""";
		BufferedImage image = read(SvgRasterizer.toPng(bytes(svg)));
		assertEquals(SvgRasterizer.MAX_SIDE, image.getWidth());
		assertTrue(image.getHeight() < 1000, "비율을 유지해 줄어야 한다");
	}

	@Test
	void sameSvgGivesSamePng() {
		assertArrayEquals(SvgRasterizer.toPng(bytes(DIAGRAM)), SvgRasterizer.toPng(bytes(DIAGRAM)));
	}

	@Test
	void doesNotLoadExternalImages() throws IOException {
		// 외부 파일을 읽지 않으므로 이미지 자리는 투명하게 남는다.
		String svg = """
				<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="10" height="10">
				  <image href="https://example.com/a.png" width="10" height="10"/>
				</svg>""";
		BufferedImage image = read(SvgRasterizer.toPng(bytes(svg)));
		assertEquals(0, image.getRGB(5, 5) >>> 24);
	}

	@Test
	void notSvgFails() {
		assertThrows(ImageDownloadException.class, () -> SvgRasterizer.toPng(bytes("<html>not svg</html>")));
	}

	@Test
	void brokenXmlFails() {
		assertThrows(ImageDownloadException.class, () -> SvgRasterizer.toPng(bytes("<svg")));
	}

	@Test
	void normalizesFontFamilyInAttributesStyleAttributesAndStyleElements() {
		String svg = """
				<svg><style>.a{font-family:"trebuchet ms",verdana,arial;fill:red} .m{font-family: Consolas, monospace}</style>
				<text font-family="Arial, 'Noto Sans KR'">a</text>
				<text font-family='Georgia, serif'>b</text>
				<text style="font-size:12px;font-family: Pretendard, 'Segoe UI';fill:#333">c</text>
				<text font-family="&quot;Noto Sans&quot;, sans-serif">d</text></svg>""";

		assertEquals("""
				<svg><style>.a{font-family:sans-serif;fill:red} .m{font-family:monospace}</style>
				<text font-family="sans-serif">a</text>
				<text font-family='serif'>b</text>
				<text style="font-size:12px;font-family:sans-serif;fill:#333">c</text>
				<text font-family="sans-serif">d</text></svg>""", SvgRasterizer.normalizeFonts(svg));
	}

	@Test
	void genericFamilyClassification() {
		assertEquals("sans-serif", SvgRasterizer.genericFamily("system-ui, -apple-system, sans-serif"));
		assertEquals("sans-serif", SvgRasterizer.genericFamily("'Noto Serif KR', 'Noto Sans KR'"));
		assertEquals("serif", SvgRasterizer.genericFamily("'Times New Roman', serif"));
		assertEquals("serif", SvgRasterizer.genericFamily("나눔명조"));
		assertEquals("monospace", SvgRasterizer.genericFamily("'JetBrains Mono', D2Coding"));
		assertEquals("monospace", SvgRasterizer.genericFamily("SFMono-Regular, Menlo"));
	}

	@Test
	void koreanTextIsNotTofuWithLatinOnlyFontFirst() throws IOException {
		// Arial에는 한글 글자가 없어 그대로 그리면 □로 깨진다. sans-serif로 바꿔 그리므로 결과가 sans-serif와 같아야 한다.
		String text = "<text x='0' y='40' font-size='40' %s>한</text>";
		String svg = "<svg xmlns='http://www.w3.org/2000/svg' width='50' height='50'>" + text + "</svg>";
		byte[] normalized = SvgRasterizer.toPng(bytes(svg.formatted("font-family='Arial'")));
		byte[] logical = SvgRasterizer.toPng(bytes(svg.formatted("font-family='sans-serif'")));
		assertArrayEquals(logical, normalized);
	}

	@Test
	void detectsSvgByContentTypeOrPath() {
		assertTrue(SvgRasterizer.isSvg("https://x/a", "image/svg+xml"));
		assertTrue(SvgRasterizer.isSvg("https://x/a.SVG?X-Amz-Expires=3600", ""));
		assertFalse(SvgRasterizer.isSvg("https://x/a.png?name=b.svg", "image/png"));
		assertFalse(SvgRasterizer.isSvg(null, ""));
		assertNotEquals(true, SvgRasterizer.isSvg("https://x/svg", "image/png"));
	}

}
