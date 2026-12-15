package dev.notioncli.app;

import java.util.List;

import org.springframework.stereotype.Service;

import dev.notioncli.convert.ConversionResult;
import dev.notioncli.convert.HtmlConverter;
import dev.notioncli.convert.ImageRef;
import dev.notioncli.notion.BlockTreeLoader;
import dev.notioncli.notion.PageIdParser;
import dev.notioncli.notion.model.Block;

/** 노션 페이지 URL을 받아 조회 → 변환을 이어 붙인다. */
@Service
public class ConvertService {

	private final BlockTreeLoader loader;

	private final HtmlConverter converter = HtmlConverter.withDefaultRenderers();

	public ConvertService(BlockTreeLoader loader) {
		this.loader = loader;
	}

	public PageConversion convert(String pageUrl) {
		String pageId = PageIdParser.parse(pageUrl);
		String title = loader.loadTitle(pageId);
		List<Block> blocks = loader.load(pageId);
		return new PageConversion(pageId, title, converter.convert(blocks));
	}

	/**
	 * 페이지를 다시 조회해 이미지 목록만 돌려준다. 노션 파일 URL은 약 1시간 뒤 만료되므로 zip을 만들 때마다 새 URL을 받는다. 변환이
	 * 결정적이므로 번호와 파일 이름은 변환 결과와 같다.
	 */
	public List<ImageRef> images(String pageUrlOrId) {
		String pageId = PageIdParser.parse(pageUrlOrId);
		return converter.convert(loader.load(pageId)).images();
	}

	public record PageConversion(String pageId, String title, ConversionResult result) {
	}

}
