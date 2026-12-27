package com.hearthy.platform;

import org.springframework.http.HttpStatus;

/**
 * Erro de negócio ou de protocolo, respondido como RFC 9457 (Problem Details).
 * O {@code code} é fixo em inglês e é o que o cliente usa para decidir a mensagem.
 */
public class ApiException extends RuntimeException {

	private final HttpStatus status;
	private final String code;

	public ApiException(HttpStatus status, String code, String message) {
		super(message);
		this.status = status;
		this.code = code;
	}

	public HttpStatus status() {
		return status;
	}

	public String code() {
		return code;
	}
}
