package dev.notioncli.api;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.notioncli.app.ConvertService;
import dev.notioncli.app.ImageZipService;
import dev.notioncli.app.NoImagesException;
import dev.notioncli.notion.NotionApiException;

@WebMvcTest(ConvertController.class)
class ConvertControllerTest {

	private static final String PAGE_ID = "0123456789abcdef0123456789abcdef";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private ConvertService convertService;

	@MockitoBean
	private ImageZipService imageZipService;

	@Test
	void imagesZipReturnsAttachment() throws Exception {
		given(this.imageZipService.create(PAGE_ID))
			.willReturn(new ImageZipService.ImageZip(new byte[] { 'P', 'K' }, 3, 1));

		this.mvc.perform(get("/api/pages/{id}/images.zip", PAGE_ID))
			.andExpect(status().isOk())
			.andExpect(content().contentType("application/zip"))
			.andExpect(header().string("Content-Disposition", "attachment; filename=\"images.zip\""))
			.andExpect(header().string(ConvertController.MISSING_HEADER, "1"))
			.andExpect(content().bytes(new byte[] { 'P', 'K' }));
	}

	@Test
	void pageWithoutImagesIs404() throws Exception {
		given(this.imageZipService.create(PAGE_ID)).willThrow(new NoImagesException());

		this.mvc.perform(get("/api/pages/{id}/images.zip", PAGE_ID))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("이 페이지에는 이미지가 없습니다."));
	}

	@Test
	void invalidPageIdIs400() throws Exception {
		given(this.imageZipService.create("nope"))
			.willThrow(new IllegalArgumentException("URL에서 노션 페이지 ID를 찾지 못했습니다: nope"));

		this.mvc.perform(get("/api/pages/{id}/images.zip", "nope")).andExpect(status().isBadRequest());
	}

	@Test
	void notionConnectionFailureIs502WithDetail() throws Exception {
		given(this.imageZipService.create(PAGE_ID))
			.willThrow(new NotionApiException(0, "Notion에 연결하지 못했습니다. 인터넷 연결을 확인하세요."));

		this.mvc.perform(get("/api/pages/{id}/images.zip", PAGE_ID))
			.andExpect(status().isBadGateway())
			.andExpect(jsonPath("$.detail").value("Notion에 연결하지 못했습니다. 인터넷 연결을 확인하세요."));
	}

}
