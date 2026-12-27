package com.hearthy.platform;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/**
 * Cursor opaco de paginação por chave (instante de criação, id). Ordem decrescente.
 * Não é assinado: só define onde a página seguinte começa, não concede acesso.
 */
public record Cursor(Instant at, UUID id) {

	public String encode() {
		String raw = at.toString() + "|" + id;
		return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
	}

	public static Cursor decode(String value) {
		try {
			String raw = new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
			int bar = raw.indexOf('|');
			return new Cursor(Instant.parse(raw.substring(0, bar)), UUID.fromString(raw.substring(bar + 1)));
		} catch (IllegalArgumentException | DateTimeParseException | StringIndexOutOfBoundsException e) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Cursor inválido.");
		}
	}
}
