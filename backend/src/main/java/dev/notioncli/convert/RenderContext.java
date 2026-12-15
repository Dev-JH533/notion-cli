package dev.notioncli.convert;

import java.util.ArrayList;
import java.util.List;

import dev.notioncli.notion.model.Block;

/** 변환 한 번 동안 공유하는 상태: 이미지 번호, 경고 목록, 하위 블록 렌더링. */
public final class RenderContext {

	private final HtmlConverter converter;

	private final List<ImageRef> images = new ArrayList<>();

	private final List<String> warnings = new ArrayList<>();

	RenderContext(HtmlConverter converter) {
		this.converter = converter;
	}

	public String renderChildren(Block block) {
		return converter.renderBlocks(block.children(), this);
	}

	public ImageRef addImage(String originalName, String url, boolean external, String caption) {
		int index = images.size() + 1;
		ImageRef ref = new ImageRef(index, "%02d_%s".formatted(index, originalName), url, external, caption);
		images.add(ref);
		return ref;
	}

	public void warn(String message) {
		warnings.add(message);
	}

	List<ImageRef> images() {
		return List.copyOf(images);
	}

	List<String> warnings() {
		return List.copyOf(warnings);
	}

}
