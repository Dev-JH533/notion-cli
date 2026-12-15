package dev.notioncli.app;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import dev.notioncli.convert.ImageRef;
import dev.notioncli.image.DownloadedImage;
import dev.notioncli.image.ImageDownloadException;
import dev.notioncli.image.ImageDownloader;
import dev.notioncli.image.ImageZipWriter;
import dev.notioncli.image.SvgRasterizer;

/**
 * 페이지의 이미지를 모두 내려받아 zip으로 묶는다(docs/decisions/0005).
 *
 * <p>
 * 받지 못한 이미지는 건너뛰고 zip 안 누락 목록에 적는다. 응답을 보내기 전에 모두 받아 두므로 페이지 조회가 실패하면 일반 오류 응답이 나간다.
 */
@Service
public class ImageZipService {

	private final Function<String, List<ImageRef>> imageLister;

	private final Function<String, DownloadedImage> downloader;

	@Autowired
	public ImageZipService(ConvertService convertService, ImageDownloader downloader) {
		this(convertService::images, downloader::download);
	}

	/** 테스트용: 노션 조회와 다운로드를 함수로 바꿔 넣는다. */
	ImageZipService(Function<String, List<ImageRef>> imageLister, Function<String, DownloadedImage> downloader) {
		this.imageLister = imageLister;
		this.downloader = downloader;
	}

	public ImageZip create(String pageUrlOrId) {
		List<ImageRef> refs = imageLister.apply(pageUrlOrId);
		if (refs.isEmpty()) {
			throw new NoImagesException();
		}
		List<ImageZipWriter.Item> items = new ArrayList<>();
		List<ImageZipWriter.Missing> missing = new ArrayList<>();
		for (ImageRef ref : refs) {
			try {
				DownloadedImage image = toUploadable(ref.url(), downloader.apply(ref.url()));
				items.add(new ImageZipWriter.Item(ImageZipWriter.withExtension(ref.fileName(), image.contentType()),
						image.bytes()));
			}
			catch (ImageDownloadException ex) {
				missing.add(new ImageZipWriter.Missing(ref.fileName(), ref.url(), ex.getMessage()));
			}
		}
		var out = new ByteArrayOutputStream();
		try {
			ImageZipWriter.write(items, missing, out);
		}
		catch (IOException ex) {
			// 메모리에 쓰므로 실제로는 일어나지 않는다.
			throw new UncheckedIOException(ex);
		}
		return new ImageZip(out.toByteArray(), refs.size(), missing.size());
	}

	/**
	 * Tistory가 받지 않는 SVG는 PNG로 바꾼다. 본문 박스의 파일 이름은 변환할 때 이미 .png로 바뀌어 있다(ImageRenderer).
	 */
	private static DownloadedImage toUploadable(String url, DownloadedImage image) {
		if (!SvgRasterizer.isSvg(url, image.contentType())) {
			return image;
		}
		try {
			return new DownloadedImage(SvgRasterizer.toPng(image.bytes()), "image/png");
		}
		catch (ImageDownloadException ex) {
			throw ex;
		}
		catch (RuntimeException ex) {
			throw new ImageDownloadException("SVG를 PNG로 바꾸지 못했습니다: " + ex.getMessage());
		}
	}

	/**
	 * @param bytes zip 파일 내용
	 * @param total 페이지의 이미지 수
	 * @param missing 받지 못한 이미지 수
	 */
	public record ImageZip(byte[] bytes, int total, int missing) {
	}

}
