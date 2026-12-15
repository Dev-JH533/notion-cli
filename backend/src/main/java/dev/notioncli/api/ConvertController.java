package dev.notioncli.api;

import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.notioncli.app.ConvertService;
import dev.notioncli.convert.ImageRef;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api")
public class ConvertController {

	private final ConvertService convertService;

	public ConvertController(ConvertService convertService) {
		this.convertService = convertService;
	}

	@PostMapping("/convert")
	public ConvertResponse convert(@Valid @RequestBody ConvertRequest request) {
		var page = convertService.convert(request.pageUrl());
		var r = page.result();
		return new ConvertResponse(page.pageId(), page.title(), r.html(), r.images(), r.warnings());
	}

	public record ConvertRequest(@NotBlank String pageUrl) {
	}

	public record ConvertResponse(String pageId, String title, String html, List<ImageRef> images,
			List<String> warnings) {
	}

}
