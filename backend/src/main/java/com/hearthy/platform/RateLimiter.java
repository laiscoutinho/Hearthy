package com.hearthy.platform;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Limite de requisições por janela fixa, em memória.
 * Serve para cadastro, entrada e reenvio de e-mail. Com várias instâncias,
 * o contador passa a ser compartilhado (Redis ou banco), o que fica registrado em pendências.
 */
@Component
public class RateLimiter {

	private static final long PURGE_THRESHOLD = 10_000;
	private static final long PURGE_AGE_MILLIS = Duration.ofDays(1).toMillis();

	private record Window(long startMillis, int count) {
	}

	private final Clock clock;
	private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

	public RateLimiter(Clock clock) {
		this.clock = clock;
	}

	/**
	 * Conta uma tentativa para a chave. Lança 429 quando passa de {@code limit} dentro de {@code window}.
	 */
	public void check(String key, int limit, Duration window) {
		long now = clock.millis();
		long windowMillis = window.toMillis();
		if (windows.size() > PURGE_THRESHOLD) {
			windows.values().removeIf(w -> now - w.startMillis() > PURGE_AGE_MILLIS);
		}
		boolean[] exceeded = {false};
		windows.compute(key, (k, current) -> {
			if (current == null || now - current.startMillis() >= windowMillis) {
				return new Window(now, 1);
			}
			if (current.count() >= limit) {
				exceeded[0] = true;
				return current;
			}
			return new Window(current.startMillis(), current.count() + 1);
		});
		if (exceeded[0]) {
			throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
					"Muitas tentativas. Espere um pouco e tente de novo.");
		}
	}

	/** Zera todos os contadores. Usado pelos testes de integração entre um caso e outro. */
	public void clear() {
		windows.clear();
	}
}
