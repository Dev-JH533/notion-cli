package dev.notioncli.convert;

import java.util.Set;

import dev.notioncli.notion.model.Block;

/**
 * 블록 유형별 HTML 변환기. 새 블록 유형은 이 인터페이스를 구현하고 {@link HtmlConverter#withDefaultRenderers()}에
 * 등록한다.
 */
public interface BlockRenderer {

	/** 이 변환기가 처리하는 Notion 블록 유형 이름. */
	Set<String> types();

	String render(Block block, RenderContext ctx);

}
