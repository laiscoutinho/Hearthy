package com.hearthy.identity.internal;

import com.hearthy.platform.ApiException;
import com.hearthy.platform.Cookies;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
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

	private final AuthService authService;
	private final AuthCookies cookies;

	AuthController(AuthService authService, AuthCookies cookies) {
		this.authService = authService;
		this.cookies = cookies;
	}

	@PostMapping("/auth/signup")
	@ResponseStatus(HttpStatus.ACCEPTED)
	void signup(@Valid @RequestBody SignupRequest request) {
		authService.signup(request.email(), request.password(), request.displayName());
	}

	@PostMapping("/auth/verify-email")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
		authService.verifyEmail(request.token());
	}

	@PostMapping("/auth/resend-verification")
	@ResponseStatus(HttpStatus.ACCEPTED)
	void resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
		authService.resendVerification(request.email());
	}

	@PostMapping("/auth/login")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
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

	@GetMapping("/me")
	MeResponse me(HttpServletRequest request) {
		CurrentUser user = (CurrentUser) request.getAttribute(SessionFilter.CURRENT_USER_ATTRIBUTE);
		if (user == null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Entre para continuar.");
		}
		return new MeResponse(user.id(), user.email(), user.displayName(), user.emailVerified(), user.createdAt());
	}
}
