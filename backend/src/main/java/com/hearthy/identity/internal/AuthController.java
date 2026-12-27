package com.hearthy.identity.internal;

import com.hearthy.platform.ApiException;
import com.hearthy.platform.Cookies;
import com.hearthy.platform.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1")
class AuthController {

	record SignupRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(min = 10, max = 128) String password,
			@NotBlank @Size(min = 2, max = 60) String displayName) {
	}

	record LoginRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(max = 128) String password) {
	}

	record VerifyEmailRequest(@NotBlank @Size(max = 200) String token) {
	}

	record ResendVerificationRequest(@NotBlank @Email @Size(max = 254) String email) {
	}

	record MeResponse(UUID id, String email, String displayName, boolean emailVerified, Instant createdAt) {
	}

	// Limites por janela fixa. Ver docs/decisoes.md (seção de identidade).
	static final int SIGNUP_PER_IP = 20;
	static final Duration SIGNUP_WINDOW = Duration.ofHours(1);
	static final int LOGIN_PER_IP = 30;
	static final int LOGIN_PER_EMAIL = 10;
	static final Duration LOGIN_WINDOW = Duration.ofMinutes(15);
	static final int RESEND_PER_IP = 20;
	static final int RESEND_PER_EMAIL = 3;
	static final Duration RESEND_WINDOW = Duration.ofHours(1);

	private final AuthService authService;
	private final AuthCookies cookies;
	private final RateLimiter rateLimiter;

	AuthController(AuthService authService, AuthCookies cookies, RateLimiter rateLimiter) {
		this.authService = authService;
		this.cookies = cookies;
		this.rateLimiter = rateLimiter;
	}

	@PostMapping("/auth/signup")
	@ResponseStatus(HttpStatus.ACCEPTED)
	void signup(@Valid @RequestBody SignupRequest request, HttpServletRequest http) {
		rateLimiter.check("signup:ip:" + http.getRemoteAddr(), SIGNUP_PER_IP, SIGNUP_WINDOW);
		authService.signup(request.email(), request.password(), request.displayName());
	}

	@PostMapping("/auth/verify-email")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
		authService.verifyEmail(request.token());
	}

	@PostMapping("/auth/resend-verification")
	@ResponseStatus(HttpStatus.ACCEPTED)
	void resendVerification(@Valid @RequestBody ResendVerificationRequest request, HttpServletRequest http) {
		rateLimiter.check("resend:ip:" + http.getRemoteAddr(), RESEND_PER_IP, RESEND_WINDOW);
		rateLimiter.check("resend:email:" + normalize(request.email()), RESEND_PER_EMAIL, RESEND_WINDOW);
		authService.resendVerification(request.email());
	}

	@PostMapping("/auth/login")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void login(@Valid @RequestBody LoginRequest request, HttpServletRequest http, HttpServletResponse response) {
		rateLimiter.check("login:ip:" + http.getRemoteAddr(), LOGIN_PER_IP, LOGIN_WINDOW);
		rateLimiter.check("login:email:" + normalize(request.email()), LOGIN_PER_EMAIL, LOGIN_WINDOW);
		cookies.write(response, authService.login(request.email(), request.password()));
	}

	@PostMapping("/auth/refresh")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void refresh(HttpServletRequest request, HttpServletResponse response) {
		String refresh = SessionFilter.cookie(request, Cookies.REFRESH);
		if (refresh == null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_INVALID", "Sua sessão expirou. Entre de novo.");
		}
		cookies.write(response, authService.refresh(refresh));
	}

	@PostMapping("/auth/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void logout(HttpServletRequest request, HttpServletResponse response) {
		authService.logout(SessionFilter.cookie(request, Cookies.SESSION),
				SessionFilter.cookie(request, Cookies.REFRESH));
		cookies.clear(response);
	}

	private static String normalize(String email) {
		return email.strip().toLowerCase(Locale.ROOT);
	}

	/**
	 * Sessões ativas da conta. {@code lastUsedAt} ainda não é registrado: vai como null até o
	 * banco guardar o último uso (ver docs/pendencias.md).
	 */
	record SessionItem(UUID id, Instant createdAt, Instant lastUsedAt, boolean current) {
	}

	record SessionList(List<SessionItem> data) {
	}

	@GetMapping("/auth/sessions")
	SessionList sessions(HttpServletRequest request) {
		CurrentUser user = requireUser(request);
		List<SessionItem> items = authService.listSessions(user.id(), SessionFilter.cookie(request, Cookies.SESSION))
				.stream()
				.map(session -> new SessionItem(session.id(), session.createdAt(), null, session.current()))
				.toList();
		return new SessionList(items);
	}

	@DeleteMapping("/auth/sessions/{sessionId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void revokeSession(HttpServletRequest request, @PathVariable UUID sessionId) {
		authService.revokeSession(requireUser(request).id(), sessionId);
	}

	private static CurrentUser requireUser(HttpServletRequest request) {
		CurrentUser user = (CurrentUser) request.getAttribute(SessionFilter.CURRENT_USER_ATTRIBUTE);
		if (user == null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Entre para continuar.");
		}
		return user;
	}

	@GetMapping("/me")
	MeResponse me(HttpServletRequest request) {
		CurrentUser user = (CurrentUser) request.getAttribute(SessionFilter.CURRENT_USER_ATTRIBUTE);
		if (user == null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Entre para continuar.");
		}
		return new MeResponse(user.id(), user.email(), user.displayName(), user.emailVerified(), user.createdAt());
	}
}
