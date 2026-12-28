package com.hearthy.identity.internal;

import com.hearthy.identity.internal.auth.AuthController;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

class RateLimitIntegrationTest extends IntegrationTest {

	private static final String PASSWORD = "senha-forte-x7";

	private static String signup(String email) {
		return "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Ana Lima\",\"acceptTerms\":true}";
	}

	@Test
	void loginIsBlockedAfterTooManyAttemptsForTheSameEmail() throws Exception {
		var client = newClient();
		String body = "{\"email\":\"ana@example.com\",\"password\":\"errada-errada\"}";
		for (int i = 0; i < AuthController.LOGIN_PER_EMAIL; i++) {
			client.post("/v1/auth/login", body);
		}
		MvcResult blocked = client.post("/v1/auth/login", body);
		assertThat(blocked.getResponse().getStatus()).isEqualTo(429);
		assertThat(blocked.getResponse().getContentAsString())
				.contains("RATE_LIMITED");
	}

	@Test
	void signupIsBlockedAfterTooManyRequestsFromTheSameAddress() throws Exception {
		var client = newClient();
		for (int i = 0; i < AuthController.SIGNUP_PER_IP; i++) {
			client.post("/v1/auth/signup", signup("pessoa" + i + "@example.com"));
		}
		MvcResult blocked = client.post("/v1/auth/signup", signup("ultima@example.com"));
		assertThat(blocked.getResponse().getStatus()).isEqualTo(429);
	}

	@Test
	void resendStopsSendingMailForTheSameEmailAfterTheLimit() throws Exception {
		var client = newClient();
		client.post("/v1/auth/signup", signup("ana@example.com"));
		String resend = "{\"email\":\"ana@example.com\"}";
		for (int i = 0; i < AuthController.RESEND_PER_EMAIL; i++) {
			client.post("/v1/auth/resend-verification", resend);
		}
		MvcResult blocked = client.post("/v1/auth/resend-verification", resend);
		assertThat(blocked.getResponse().getStatus()).isEqualTo(429);
		// 1 do cadastro + RESEND_PER_EMAIL reenvios; o bloqueado não envia.
		assertMailCount(1 + AuthController.RESEND_PER_EMAIL);
	}
}
