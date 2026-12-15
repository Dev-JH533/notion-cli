package dev.notioncli.app;

import java.util.List;

import org.springframework.stereotype.Service;

import dev.notioncli.convert.ConversionResult;
import dev.notioncli.convert.HtmlConverter;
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

	public record PageConversion(String pageId, String title, ConversionResult result) {
	}

}
