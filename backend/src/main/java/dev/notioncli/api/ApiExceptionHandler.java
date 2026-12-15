package dev.notioncli.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import dev.notioncli.app.NoImagesException;
import dev.notioncli.notion.NotionApiException;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(IllegalArgumentException.class)
	ProblemDetail badRequest(IllegalArgumentException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
	}

	@ExceptionHandler(NoImagesException.class)
	ProblemDetail noImages(NoImagesException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
	}

	@ExceptionHandler(NotionApiException.class)
	ProblemDetail notion(NotionApiException e) {
		HttpStatus status = switch (e.status()) {
			case 401, 404 -> HttpStatus.valueOf(e.status());
			default -> HttpStatus.BAD_GATEWAY;
		};
		return ProblemDetail.forStatusAndDetail(status, e.getMessage());
	}

}
