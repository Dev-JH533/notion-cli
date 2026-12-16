package dev.notioncli.convert;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 변환한 HTML을 편집기에서 읽기 쉽게 줄을 나누고 들여쓴다.
 *
 * <ul>
 * <li>블록 요소를 품은 요소는 시작 태그, 안의 내용, 닫는 태그를 각각 다른 줄에 두고 안쪽을 {@value #INDENT_WIDTH}칸
 * 들여쓴다.</li>
 * <li>글자와 인라인 요소가 이어진 부분은 한 줄로 둔다. 그 사이에 줄바꿈을 넣으면 화면에 공백이 생기기 때문이다.</li>
 * <li>{@code <pre>} 안은 그대로 둔다. 코드의 줄바꿈과 공백이 화면에 그대로 보이는 곳이다.</li>
 * </ul>
 *
 * 블록 경계에 붙은 줄바꿈과 들여쓰기만 더하거나 빼므로 화면 모양은 바뀌지 않는다. 같은 입력이면 같은 출력이다.
 */
public final class HtmlFormatter {

	static final int INDENT_WIDTH = 2;

	private static final String INDENT = " ".repeat(INDENT_WIDTH);

	/** 화면에서 줄을 바꾸는 요소. 이 요소의 앞뒤 줄바꿈은 화면에 영향이 없다. */
	private static final Set<String> BLOCK = Set.of("address", "article", "aside", "blockquote", "caption", "col",
			"colgroup", "dd", "details", "div", "dl", "dt", "figcaption", "figure", "footer", "h1", "h2", "h3", "h4",
			"h5", "h6", "header", "hr", "li", "main", "nav", "ol", "p", "pre", "section", "summary", "table", "tbody",
			"td", "tfoot", "th", "thead", "tr", "ul");

	/** 닫는 태그가 없는 요소. */
	private static final Set<String> VOID = Set.of("area", "base", "br", "col", "embed", "hr", "img", "input", "link",
			"meta", "source", "track", "wbr");

	/** 안의 글자를 한 글자도 바꾸면 안 되는 요소. */
	private static final Set<String> RAW = Set.of("pre", "textarea", "script", "style");

	/** 앞쪽의 줄바꿈과 그 앞뒤 공백(들여쓰기) */
	private static final Pattern LEADING_BREAK = Pattern.compile("^[ \\t]*\\n[ \\t\\n]*");

	/** 뒤쪽의 줄바꿈과 그 앞뒤 공백 */
	private static final Pattern TRAILING_BREAK = Pattern.compile("[ \\t\\n]*\\n[ \\t]*$");

	private static final Pattern TAG_NAME = Pattern.compile("<(/?)([a-zA-Z][a-zA-Z0-9-]*)");

	private HtmlFormatter() {
	}

	public static String format(String html) {
		Node root = parse(html);
		List<String> lines = new ArrayList<>();
		renderChildren(html, root.children, 0, lines);
		return lines.isEmpty() ? "" : String.join("\n", lines) + "\n";
	}

	/** 태그와 글자의 원본 위치를 기억하는 트리 노드. 글자 노드는 tag가 null이다. */
	private static final class Node {

		final String tag;

		final int start;

		/** 시작 태그의 끝(&gt; 다음) 위치 */
		int openEnd;

		/** 닫는 태그의 시작 위치. 닫는 태그가 없으면 end와 같다. */
		int closeStart;

		int end;

		final List<Node> children = new ArrayList<>();

		Node(String tag, int start) {
			this.tag = tag;
			this.start = start;
		}

		boolean isText() {
			return tag == null;
		}

		/** 블록 요소이거나 블록 요소를 품고 있으면 앞뒤로 줄을 바꿀 수 있다. */
		boolean isBlockLike() {
			if (isText()) {
				return false;
			}
			return BLOCK.contains(tag) || hasBlockChild();
		}

		boolean hasBlockChild() {
			if (RAW.contains(tag)) {
				return false;
			}
			for (Node child : children) {
				if (child.isBlockLike()) {
					return true;
				}
			}
			return false;
		}

	}

	private static Node parse(String html) {
		Node root = new Node("", 0);
		Deque<Node> open = new ArrayDeque<>();
		open.push(root);
		int i = 0;
		while (i < html.length()) {
			int lt = html.indexOf('<', i);
			if (lt < 0) {
				addText(open.peek(), i, html.length());
				break;
			}
			if (lt > i) {
				addText(open.peek(), i, lt);
			}
			int gt = tagEnd(html, lt);
			Matcher m = TAG_NAME.matcher(html).region(lt, html.length());
			if (gt < 0 || !m.lookingAt()) {
				// 태그가 아닌 '<'나 주석은 글자로 다룬다.
				int end = (gt < 0) ? lt + 1 : gt + 1;
				addText(open.peek(), lt, end);
				i = end;
				continue;
			}
			String name = m.group(2).toLowerCase(Locale.ROOT);
			i = gt + 1;
			if (m.group(1).isEmpty()) {
				Node element = new Node(name, lt);
				element.openEnd = i;
				open.peek().children.add(element);
				if (VOID.contains(name) || html.charAt(gt - 1) == '/') {
					element.closeStart = i;
					element.end = i;
				}
				else if (RAW.contains(name)) {
					element.closeStart = indexOfCloseTag(html, name, i);
					element.end = closeTagEnd(html, element.closeStart);
					i = element.end;
				}
				else {
					open.push(element);
				}
			}
			else if (isOpen(open, name)) {
				// 닫는 태그를 빠뜨린 안쪽 요소는 여기서 함께 닫힌 것으로 본다(닫는 태그 줄 없음).
				Node closed;
				do {
					closed = open.pop();
					closed.closeStart = lt;
					closed.end = closed.tag.equals(name) ? i : lt;
				}
				while (!closed.tag.equals(name));
			}
			else {
				addText(open.peek(), lt, i);
			}
		}
		while (open.size() > 1) {
			Node unclosed = open.pop();
			unclosed.closeStart = html.length();
			unclosed.end = html.length();
		}
		return root;
	}

	private static void addText(Node parent, int start, int end) {
		Node text = new Node(null, start);
		text.end = end;
		parent.children.add(text);
	}

	private static boolean isOpen(Deque<Node> open, String name) {
		for (Node node : open) {
			if (name.equals(node.tag)) {
				return true;
			}
		}
		return false;
	}

	/** lt부터 따옴표 안을 건너뛰며 태그를 닫는 '&gt;' 위치를 찾는다. 없으면 -1. */
	private static int tagEnd(String html, int lt) {
		char quote = 0;
		for (int i = lt + 1; i < html.length(); i++) {
			char c = html.charAt(i);
			if (quote != 0) {
				if (c == quote) {
					quote = 0;
				}
			}
			else if (c == '"' || c == '\'') {
				quote = c;
			}
			else if (c == '>') {
				return i;
			}
		}
		return -1;
	}

	private static int indexOfCloseTag(String html, String name, int from) {
		String close = "</" + name;
		for (int i = from; i <= html.length() - close.length(); i++) {
			if (html.regionMatches(true, i, close, 0, close.length())) {
				return i;
			}
		}
		return html.length();
	}

	private static int closeTagEnd(String html, int closeStart) {
		if (closeStart >= html.length()) {
			return html.length();
		}
		int gt = html.indexOf('>', closeStart);
		return (gt < 0) ? html.length() : gt + 1;
	}

	/** 블록은 한 줄씩, 그 사이에 이어진 글자와 인라인 요소는 묶어서 한 줄로 쓴다. */
	private static void renderChildren(String html, List<Node> children, int depth, List<String> lines) {
		int runStart = -1;
		int runEnd = -1;
		for (Node child : children) {
			if (child.isBlockLike()) {
				addRun(html, runStart, runEnd, depth, lines);
				runStart = -1;
				renderBlock(html, child, depth, lines);
			}
			else {
				if (runStart < 0) {
					runStart = child.start;
				}
				runEnd = child.end;
			}
		}
		addRun(html, runStart, runEnd, depth, lines);
	}

	private static void renderBlock(String html, Node block, int depth, List<String> lines) {
		String indent = INDENT.repeat(depth);
		if (!block.hasBlockChild()) {
			lines.add(indent + html.substring(block.start, block.end));
			return;
		}
		lines.add(indent + html.substring(block.start, block.openEnd));
		renderChildren(html, block.children, depth + 1, lines);
		if (block.closeStart < block.end) {
			lines.add(indent + html.substring(block.closeStart, block.end));
		}
	}

	/**
	 * 블록 경계에 붙은 줄바꿈과 들여쓰기는 화면에 영향이 없으므로 떼어 낸다. 공백뿐인 부분은 버린다. 줄바꿈이 없는 공백은 글자 사이 공백일 수 있어
	 * 그대로 둔다.
	 */
	private static void addRun(String html, int start, int end, int depth, List<String> lines) {
		if (start < 0) {
			return;
		}
		String run = LEADING_BREAK.matcher(html.substring(start, end)).replaceFirst("");
		run = TRAILING_BREAK.matcher(run).replaceFirst("");
		if (!run.isBlank()) {
			lines.add(INDENT.repeat(depth) + run);
		}
	}

}
