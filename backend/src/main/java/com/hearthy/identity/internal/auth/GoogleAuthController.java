package com.hearthy.identity.internal.auth;

import com.hearthy.identity.internal.session.SessionFilter;
import com.hearthy.platform.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.hearthy.identity.internal.session.Tokens;

/**
 * Fluxo de navegador: o login é uma navegação de topo, então as respostas são redirecionamentos para o site.
 * O estado vai num cookie HttpOnly de vida curta, lido de volta no retorno. O cookie usa SameSite=Lax,
 * porque o Strict não acompanha a volta de outro site (o Google) e o retorno não chegaria com o cookie.
 */
@RestController
@RequestMapping("/v1/auth/google")
public class GoogleAuthController {

	public static final String STATE_COOKIE = "hearthy_google_state";
	static final Duration STATE_TTL = Duration.ofMinutes(10);

	private final GoogleOAuthClient google;
	private final GoogleLoginService loginService;
	private final AuthCookies cookies;
	private final String frontendUrl;
	private final boolean secure;

	public GoogleAuthController(GoogleOAuthClient google, GoogleLoginService loginService, AuthCookies cookies,
			@Value("${hearthy.web.frontend-url}") String frontendUrl,
			@Value("${hearthy.web.cookie-secure}") boolean secure) {
		this.google = google;
		this.loginService = loginService;
		this.cookies = cookies;
		this.frontendUrl = frontendUrl;
		this.secure = secure;
	}

	@GetMapping("/start")
	public ResponseEntity<Void> start(HttpServletResponse response) {
		String state = Tokens.generate();
		response.addHeader(HttpHeaders.SET_COOKIE, stateCookie(state, STATE_TTL).toString());
		return redirect(google.authorizationUrl(state));
	}

	@GetMapping("/callback")
	public ResponseEntity<Void> callback(@RequestParam(required = false) String code,
			@RequestParam(required = false) String state, @RequestParam(required = false) String error,
			HttpServletRequest request, HttpServletResponse response) {
		String expected = SessionFilter.cookie(request, STATE_COOKIE);
		response.addHeader(HttpHeaders.SET_COOKIE, stateCookie("", Duration.ZERO).toString());
		try {
			if (error != null) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "GOOGLE_CANCELLED", "Login com Google cancelado.");
			}
			if (code == null || state == null || expected == null
					|| !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
							state.getBytes(StandardCharsets.UTF_8))) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "GOOGLE_STATE_INVALID",
						"Não foi possível confirmar o login. Tente de novo.");
			}
			cookies.write(response, loginService.signIn(code));
			return redirect(frontendUrl + "/inicio");
		} catch (ApiException failure) {
			return redirect(frontendUrl + "/entrar?erro=" + failure.code());
		}
	}

	private ResponseCookie stateCookie(String value, Duration maxAge) {
		return ResponseCookie.from(STATE_COOKIE, value)
				.path("/v1/auth/google")
				.httpOnly(true)
				.secure(secure)
				.sameSite("Lax")
				.maxAge(maxAge)
				.build();
	}

	private static ResponseEntity<Void> redirect(String location) {
		return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(location)).build();
	}
}
