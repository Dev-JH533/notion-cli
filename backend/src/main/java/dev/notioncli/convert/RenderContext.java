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

	/** 지금 그리는 목록 항목의 중첩 단계. 목록 밖이면 0이다. */
	private int listDepth;

	public String renderChildren(Block block) {
		return converter.renderBlocks(block.children(), this);
	}

	/** 목록 항목의 하위 블록을 그린다. 그 안의 목록은 한 단계 깊은 모양(○, a …)이 된다. */
	public String renderListItemChildren(Block block) {
		listDepth++;
		try {
			return renderChildren(block);
		}
		finally {
			listDepth--;
		}
	}

	int listDepth() {
		return listDepth;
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
