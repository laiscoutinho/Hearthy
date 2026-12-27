package com.hearthy.platform;

import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
class ProblemHandler {

	@ExceptionHandler(ApiException.class)
	ResponseEntity<ProblemDetail> apiError(ApiException error) {
		return problem(error.status(), error.code(), error.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ProblemDetail> invalidFields(MethodArgumentNotValidException error) {
		String fields = error.getBindingResult().getFieldErrors().stream()
				.map(field -> field.getField())
				.distinct()
				.collect(Collectors.joining(", "));
		return problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
				"Campos inválidos: " + fields);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	ResponseEntity<ProblemDetail> invalidParameters(ConstraintViolationException error) {
		return problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Parâmetros inválidos.");
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ProblemDetail> malformedBody(HttpMessageNotReadableException error) {
		return problem(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "Corpo da requisição inválido.");
	}

	@ExceptionHandler(NoResourceFoundException.class)
	ResponseEntity<ProblemDetail> noRoute(NoResourceFoundException error) {
		return problem(HttpStatus.NOT_FOUND, "NOT_FOUND", "Endereço não encontrado.");
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ResponseEntity<ProblemDetail> methodNotAllowed(HttpRequestMethodNotSupportedException error) {
		return problem(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", "Método não permitido neste endereço.");
	}

	static ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(status.getReasonPhrase());
		problem.setProperty("code", code);
		return ResponseEntity.status(status).body(problem);
	}
}
