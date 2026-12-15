package dev.notioncli.notion;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 노션 페이지 URL 또는 ID 문자열에서 UUID 형식의 페이지 ID를 꺼낸다. */
public final class PageIdParser {

	private static final Pattern ID = Pattern
		.compile("([0-9a-fA-F]{8})-?([0-9a-fA-F]{4})-?([0-9a-fA-F]{4})-?([0-9a-fA-F]{4})-?([0-9a-fA-F]{12})");

	private PageIdParser() {
	}

	public static String parse(String urlOrId) {
		if (urlOrId == null || urlOrId.isBlank()) {
			throw new IllegalArgumentException("노션 페이지 URL이 비어 있습니다.");
		}
		// 쿼리스트링(?v=, ?pvs=)과 앵커(#블록ID) 안의 ID를 잘못 집지 않도록 경로 부분만 본다.
		String path = urlOrId.trim().split("[?#]", 2)[0];
		// 노션 URL은 "제목-ID" 형식이므로 경로에서 마지막으로 나오는 ID를 쓴다.
		String found = null;
		Matcher m = ID.matcher(path);
		while (m.find()) {
			found = String.join("-", m.group(1), m.group(2), m.group(3), m.group(4), m.group(5));
		}
		if (found == null) {
			throw new IllegalArgumentException("URL에서 노션 페이지 ID를 찾지 못했습니다: " + urlOrId);
		}
		return found.toLowerCase();
	}

}
