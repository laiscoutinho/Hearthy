package com.hearthy.identity.internal.session;

import com.hearthy.identity.internal.auth.AuthService;

import com.hearthy.platform.Cookies;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Lê o cookie de acesso e deixa o usuário na requisição. Sem cookie válido, a requisição segue anônima. */
@Component
public class SessionFilter extends OncePerRequestFilter {

	public static final String CURRENT_USER_ATTRIBUTE = "hearthy.currentUser";

	private final AuthService authService;

	public SessionFilter(AuthService authService) {
		this.authService = authService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String token = cookie(request, Cookies.SESSION);
		if (token != null) {
			authService.currentUser(token)
					.ifPresent(user -> request.setAttribute(CURRENT_USER_ATTRIBUTE, user));
		}
		chain.doFilter(request, response);
	}

	public static String cookie(HttpServletRequest request, String name) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return null;
		}
		return Arrays.stream(cookies)
				.filter(cookie -> name.equals(cookie.getName()) && !cookie.getValue().isEmpty())
				.map(Cookie::getValue)
				.findFirst()
				.orElse(null);
	}
}
