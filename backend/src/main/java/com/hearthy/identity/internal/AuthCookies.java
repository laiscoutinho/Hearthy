package com.hearthy.identity.internal;

import com.hearthy.platform.Cookies;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** Cookies de sessão: HttpOnly, Secure e SameSite=Strict. O refresh só circula em /v1/auth. */
@Component
class AuthCookies {

	private final boolean secure;
	private final Duration accessTtl;
	private final Duration refreshTtl;

	AuthCookies(@Value("${hearthy.web.cookie-secure}") boolean secure, IdentityProperties properties) {
		this.secure = secure;
		this.accessTtl = properties.accessTtl();
		this.refreshTtl = properties.refreshTtl();
	}

	void write(HttpServletResponse response, AuthService.TokenPair pair) {
		add(response, session(pair.accessToken(), accessTtl));
		add(response, refresh(pair.refreshToken(), refreshTtl));
	}

	void clear(HttpServletResponse response) {
		add(response, session("", Duration.ZERO));
		add(response, refresh("", Duration.ZERO));
	}

	private ResponseCookie session(String value, Duration maxAge) {
		return base(Cookies.SESSION, value, "/", maxAge);
	}

	private ResponseCookie refresh(String value, Duration maxAge) {
		return base(Cookies.REFRESH, value, "/v1/auth", maxAge);
	}

	private ResponseCookie base(String name, String value, String path, Duration maxAge) {
		return ResponseCookie.from(name, value)
				.path(path)
				.httpOnly(true)
				.secure(secure)
				.sameSite("Strict")
				.maxAge(maxAge)
				.build();
	}

	private static void add(HttpServletResponse response, ResponseCookie cookie) {
		response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
	}
}
