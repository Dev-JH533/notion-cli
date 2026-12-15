package dev.notioncli.image;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 내려받은 이미지들을 zip으로 묶는다. 같은 입력이면 같은 바이트가 나오도록 항목 시각을 고정한다.
 *
 * <p>
 * 받지 못한 이미지가 있으면 {@value #MISSING_LIST} 파일에 번호, 사유, 원본 URL을 적는다.
 */
public final class ImageZipWriter {

	public static final String MISSING_LIST = "누락된_이미지.txt";

	private static final LocalDateTime FIXED_TIME = LocalDateTime.of(2000, 1, 1, 0, 0);

	/** 파일 이름 끝에 확장자(점 뒤 1~5자의 영문, 숫자)가 있는지. */
	private static final Pattern HAS_EXTENSION = Pattern.compile(".*\\.[A-Za-z0-9]{1,5}$");

	private static final Map<String, String> EXTENSIONS = Map.of("image/png", "png", "image/jpeg", "jpg", "image/gif",
			"gif", "image/webp", "webp", "image/bmp", "bmp", "image/avif", "avif", "image/x-icon", "ico", "image/tiff",
			"tiff");

	private ImageZipWriter() {
	}

	/** zip에 넣을 파일. */
	public record Item(String name, byte[] bytes) {
	}

	/** 받지 못한 이미지. */
	public record Missing(String name, String url, String reason) {
	}

	public static void write(List<Item> items, List<Missing> missing, OutputStream out) throws IOException {
		try (var zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
			for (Item item : items) {
				putEntry(zip, item.name(), item.bytes());
			}
			if (!missing.isEmpty()) {
				putEntry(zip, MISSING_LIST, missingList(missing).getBytes(StandardCharsets.UTF_8));
			}
		}
	}

	/**
	 * 파일 이름에 확장자가 없으면 Content-Type으로 붙인다. 외부 이미지 URL은 확장자가 없는 경우가 많고, Tistory 업로드 창은 확장자로
	 * 파일을 거른다.
	 */
	public static String withExtension(String name, String contentType) {
		if (HAS_EXTENSION.matcher(name).matches()) {
			return name;
		}
		String ext = EXTENSIONS.get(contentType.toLowerCase());
		return (ext != null) ? name + "." + ext : name;
	}

	private static void putEntry(ZipOutputStream zip, String name, byte[] bytes) throws IOException {
		var entry = new ZipEntry(name);
		entry.setTimeLocal(FIXED_TIME);
		zip.putNextEntry(entry);
		zip.write(bytes);
		zip.closeEntry();
	}

	private static String missingList(List<Missing> missing) {
		var sb = new StringBuilder("받지 못한 이미지입니다. 원본 URL에서 직접 받아 같은 번호 위치에 올리세요.\r\n\r\n");
		for (Missing m : missing) {
			sb.append(m.name()).append("\r\n");
			sb.append("  사유: ").append(m.reason()).append("\r\n");
			sb.append("  URL: ").append(m.url()).append("\r\n\r\n");
		}
		return sb.toString();
	}

}
