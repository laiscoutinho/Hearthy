package com.hearthy.platform;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Proteção CSRF por cookie duplo: toda requisição que muda estado em /v1 precisa de um
 * cabeçalho {@code X-CSRF-Token} igual ao cookie {@code hearthy_csrf}. Também recusa origens
 * que não estão na lista permitida.
 */
@Component
class CsrfFilter extends OncePerRequestFilter {

	private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
	private static final Duration COOKIE_TTL = Duration.ofDays(30);
	private static final SecureRandom RANDOM = new SecureRandom();

	private final Set<String> allowedOrigins;
	private final boolean cookieSecure;

	CsrfFilter(
			@Value("${hearthy.web.allowed-origins}") List<String> allowedOrigins,
			@Value("${hearthy.web.cookie-secure}") boolean cookieSecure) {
		this.allowedOrigins = Set.copyOf(allowedOrigins);
		this.cookieSecure = cookieSecure;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !request.getRequestURI().startsWith("/v1/");
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String cookieValue = cookieValue(request, Cookies.CSRF);
		if (cookieValue == null) {
			cookieValue = newToken();
			response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie(cookieValue).toString());
		}

		if (SAFE_METHODS.contains(request.getMethod())) {
			chain.doFilter(request, response);
			return;
		}

		String origin = request.getHeader(HttpHeaders.ORIGIN);
		if (origin != null && !allowedOrigins.contains(origin)) {
			reject(response, "ORIGIN_NOT_ALLOWED", "Origem da requisição não permitida.");
			return;
		}

		String header = request.getHeader(Cookies.CSRF_HEADER);
		if (header == null || !matches(cookieValue, header)) {
			reject(response, "CSRF_INVALID", "Token de segurança ausente ou inválido. Recarregue a página.");
			return;
		}
		chain.doFilter(request, response);
	}

	private static boolean matches(String expected, String actual) {
		return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
	}

	private ResponseCookie csrfCookie(String value) {
		return ResponseCookie.from(Cookies.CSRF, value)
				.path("/")
				.httpOnly(false)
				.secure(cookieSecure)
				.sameSite("Strict")
				.maxAge(COOKIE_TTL)
				.build();
	}

	private static void reject(HttpServletResponse response, String code, String detail) throws IOException {
		response.setStatus(HttpStatus.FORBIDDEN.value());
		response.setContentType("application/problem+json");
		response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"Forbidden\",\"status\":403,"
				+ "\"detail\":\"" + detail + "\",\"code\":\"" + code + "\"}");
	}

	private static String cookieValue(HttpServletRequest request, String name) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return null;
		}
		return Arrays.stream(cookies)
				.filter(cookie -> name.equals(cookie.getName()))
				.map(Cookie::getValue)
				.findFirst()
				.orElse(null);
	}

	private static String newToken() {
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}
