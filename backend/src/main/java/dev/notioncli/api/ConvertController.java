package dev.notioncli.api;

import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.notioncli.app.ConvertService;
import dev.notioncli.app.ImageZipService;
import dev.notioncli.convert.ImageRef;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api")
public class ConvertController {

	/** zip에 넣지 못한 이미지 수. 프런트가 경고를 띄우는 데 쓴다. */
	static final String MISSING_HEADER = "X-Missing-Images";

	private final ConvertService convertService;

	private final ImageZipService imageZipService;

	public ConvertController(ConvertService convertService, ImageZipService imageZipService) {
		this.convertService = convertService;
		this.imageZipService = imageZipService;
	}

	@PostMapping("/convert")
	public ConvertResponse convert(@Valid @RequestBody ConvertRequest request) {
		var page = convertService.convert(request.pageUrl());
		var r = page.result();
		return new ConvertResponse(page.pageId(), page.title(), r.html(), r.images(), r.warnings());
	}

	/** 페이지를 다시 조회해 이미지를 모두 받아 zip으로 돌려준다 (docs/decisions/0005). */
	@GetMapping("/pages/{pageId}/images.zip")
	public ResponseEntity<byte[]> imagesZip(@PathVariable String pageId) {
		var zip = imageZipService.create(pageId);
		return ResponseEntity.ok()
			.contentType(MediaType.parseMediaType("application/zip"))
			.header(HttpHeaders.CONTENT_DISPOSITION,
					ContentDisposition.attachment().filename("images.zip").build().toString())
			.header(MISSING_HEADER, String.valueOf(zip.missing()))
			.body(zip.bytes());
	}

	public record ConvertRequest(@NotBlank String pageUrl) {
	}

	public record ConvertResponse(String pageId, String title, String html, List<ImageRef> images,
			List<String> warnings) {
	}

}
