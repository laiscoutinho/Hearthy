package com.hearthy.identity.internal.auth;

import com.hearthy.identity.internal.session.CurrentUser;
import com.hearthy.identity.internal.session.SessionFilter;

import com.hearthy.platform.ApiException;
import com.hearthy.platform.Cookies;
import com.hearthy.platform.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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
public class AuthController {

	public record SignupRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(min = 6, max = 64) String password,
			@NotBlank @Size(min = 2, max = 60) String displayName,
			@AssertTrue boolean acceptTerms) {
	}

	public record LoginRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(max = 128) String password) {
	}

	public record VerifyEmailRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Pattern(regexp = "\\d{6}") String code) {
	}

	public record ResendVerificationRequest(@NotBlank @Email @Size(max = 254) String email) {
	}

	public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 254) String email) {
	}

	public record ResetPasswordRequest(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Pattern(regexp = "\\d{6}") String code,
			@NotBlank @Size(min = 6, max = 64) String newPassword) {
	}

	/** avatarUpdatedAt é null sem foto; a tela usa a data como versão da imagem. */
	public record MeResponse(UUID id, String email, String displayName, boolean emailVerified, Instant createdAt,
			boolean termsAccepted, String backgroundKey, Instant avatarUpdatedAt, String planKey) {
	}

	// Limites por janela fixa. Ver docs/decisoes.md (seção de identidade).
	public static final int SIGNUP_PER_IP = 20;
	public static final Duration SIGNUP_WINDOW = Duration.ofHours(1);
	public static final int LOGIN_PER_IP = 30;
	public static final int LOGIN_PER_EMAIL = 10;
	public static final Duration LOGIN_WINDOW = Duration.ofMinutes(15);
	public static final int RESEND_PER_IP = 20;
	public static final int RESEND_PER_EMAIL = 3;
	public static final Duration RESEND_WINDOW = Duration.ofHours(1);
	public static final int VERIFY_PER_IP = 30;
	public static final int VERIFY_PER_EMAIL = 10;
	public static final Duration VERIFY_WINDOW = Duration.ofMinutes(15);
	public static final int FORGOT_PER_IP = 20;
	public static final int FORGOT_PER_EMAIL = 3;
	public static final Duration FORGOT_WINDOW = Duration.ofHours(1);
	public static final int RESET_PER_IP = 30;
	public static final int RESET_PER_EMAIL = 10;
	public static final Duration RESET_WINDOW = Duration.ofMinutes(15);

	private final AuthService authService;
	private final AuthCookies cookies;
	private final RateLimiter rateLimiter;

	public AuthController(AuthService authService, AuthCookies cookies, RateLimiter rateLimiter) {
		this.authService = authService;
		this.cookies = cookies;
		this.rateLimiter = rateLimiter;
	}

	@PostMapping("/auth/signup")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void signup(@Valid @RequestBody SignupRequest request, HttpServletRequest http) {
		rateLimiter.check("signup:ip:" + http.getRemoteAddr(), SIGNUP_PER_IP, SIGNUP_WINDOW);
		authService.signup(request.email(), request.password(), request.displayName());
	}

	@PostMapping("/auth/verify-email")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void verifyEmail(@Valid @RequestBody VerifyEmailRequest request, HttpServletRequest http) {
		rateLimiter.check("verify:ip:" + http.getRemoteAddr(), VERIFY_PER_IP, VERIFY_WINDOW);
		rateLimiter.check("verify:email:" + normalize(request.email()), VERIFY_PER_EMAIL, VERIFY_WINDOW);
		authService.verifyEmail(request.email(), request.code());
	}

	@PostMapping("/auth/resend-verification")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void resendVerification(@Valid @RequestBody ResendVerificationRequest request, HttpServletRequest http) {
		rateLimiter.check("resend:ip:" + http.getRemoteAddr(), RESEND_PER_IP, RESEND_WINDOW);
		rateLimiter.check("resend:email:" + normalize(request.email()), RESEND_PER_EMAIL, RESEND_WINDOW);
		authService.resendVerification(request.email());
	}

	/** Pede o código de troca de senha. Responde 202 com ou sem conta, então não revela quem existe. */
	@PostMapping("/auth/forgot-password")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request, HttpServletRequest http) {
		rateLimiter.check("forgot:ip:" + http.getRemoteAddr(), FORGOT_PER_IP, FORGOT_WINDOW);
		rateLimiter.check("forgot:email:" + normalize(request.email()), FORGOT_PER_EMAIL, FORGOT_WINDOW);
		authService.requestPasswordReset(request.email());
	}

	/** Troca a senha com o código recebido por e-mail. Encerra todas as sessões da conta. */
	@PostMapping("/auth/reset-password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void resetPassword(@Valid @RequestBody ResetPasswordRequest request, HttpServletRequest http) {
		rateLimiter.check("reset:ip:" + http.getRemoteAddr(), RESET_PER_IP, RESET_WINDOW);
		rateLimiter.check("reset:email:" + normalize(request.email()), RESET_PER_EMAIL, RESET_WINDOW);
		authService.resetPassword(request.email(), request.code(), request.newPassword());
	}

	@PostMapping("/auth/login")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void login(@Valid @RequestBody LoginRequest request, HttpServletRequest http, HttpServletResponse response) {
		rateLimiter.check("login:ip:" + http.getRemoteAddr(), LOGIN_PER_IP, LOGIN_WINDOW);
		rateLimiter.check("login:email:" + normalize(request.email()), LOGIN_PER_EMAIL, LOGIN_WINDOW);
		cookies.write(response, authService.login(request.email(), request.password()));
	}

	@PostMapping("/auth/refresh")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void refresh(HttpServletRequest request, HttpServletResponse response) {
		String refresh = SessionFilter.cookie(request, Cookies.REFRESH);
		if (refresh == null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_INVALID", "Sua sessão expirou. Entre de novo.");
		}
		cookies.write(response, authService.refresh(refresh));
	}

	@PostMapping("/auth/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout(HttpServletRequest request, HttpServletResponse response) {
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
	public record SessionItem(UUID id, Instant createdAt, Instant lastUsedAt, boolean current) {
	}

	public record SessionList(List<SessionItem> data) {
	}

	@GetMapping("/auth/sessions")
	public SessionList sessions(HttpServletRequest request) {
		CurrentUser user = requireUser(request);
		List<SessionItem> items = authService.listSessions(user.id(), SessionFilter.cookie(request, Cookies.SESSION))
				.stream()
				.map(session -> new SessionItem(session.id(), session.createdAt(), null, session.current()))
				.toList();
		return new SessionList(items);
	}

	@DeleteMapping("/auth/sessions/{sessionId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void revokeSession(HttpServletRequest request, @PathVariable UUID sessionId) {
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
	public MeResponse me(HttpServletRequest request) {
		CurrentUser user = (CurrentUser) request.getAttribute(SessionFilter.CURRENT_USER_ATTRIBUTE);
		if (user == null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Entre para continuar.");
		}
		return new MeResponse(user.id(), user.email(), user.displayName(), user.emailVerified(), user.createdAt(),
				user.termsAccepted(), user.backgroundKey(), user.avatarUpdatedAt(), user.planKey());
	}

	/** Aceite dos termos para conta que ainda não aceitou (ex.: entrou com Google). */
	@PostMapping("/auth/terms")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void acceptTerms(HttpServletRequest request) {
		authService.acceptTerms(requireUser(request).id());
	}
}
