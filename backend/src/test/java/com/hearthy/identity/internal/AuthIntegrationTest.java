package com.hearthy.identity.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hearthy.identity.internal.auth.AuthService;
import com.hearthy.platform.Cookies;
import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;

class AuthIntegrationTest extends IntegrationTest {

	private static final String EMAIL = "ana@example.com";
	private static final String PASSWORD = "senha-bem-longa-1";

	private static String signup(String email, String password) {
		return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\",\"displayName\":\"Ana\",\"acceptTerms\":true}";
	}

	private static String login(String email, String password) {
		return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
	}

	private static final String ANY_BODY = "{}";

	private static String verifyBody(String email, String code) {
		return "{\"email\":\"" + email + "\",\"code\":\"" + code + "\"}";
	}

	/** Cria a conta, confirma o e-mail com o código recebido e devolve o cliente já autenticado. */
	private ApiClient verifiedClient(String email) throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", signup(email, PASSWORD));
		String code = codeFrom(lastVerificationMail());
		client.post("/v1/auth/verify-email", verifyBody(email, code));
		return client;
	}

	@Test
	void signupCreatesUnverifiedAccountAndSendsVerificationMail() throws Exception {
		MvcResult result = newClient().post("/v1/auth/signup", signup(EMAIL, PASSWORD));

		assertThat(result.getResponse().getStatus()).isEqualTo(202);
		assertThat(lastVerificationMail().getAllRecipients()[0].toString()).isEqualTo(EMAIL);
		assertThat(codeFrom(lastVerificationMail())).matches("\\d{6}");
		assertThat(lastVerificationMail().getSubject()).isEqualTo("Seu código de confirmação do Hearthy");
		assertThat(plainTextOf(lastVerificationMail())).contains("http://localhost:8081/verificar-email");
		assertThat(jdbc.sql("SELECT count(*) FROM users WHERE email = :e AND email_verified_at IS NULL")
				.param("e", EMAIL).query(Integer.class).single()).isEqualTo(1);
	}

	@Test
	void signupRecordsTermsAcceptanceAndMeReportsIt() throws Exception {
		ApiClient client = verifiedClient(EMAIL);
		client.post("/v1/auth/login", login(EMAIL, PASSWORD));

		assertThat(jdbc.sql("SELECT terms_version FROM users WHERE email = :e").param("e", EMAIL)
				.query(String.class).single()).isEqualTo(AuthService.TERMS_VERSION);
		assertThat(client.get("/v1/me").getResponse().getContentAsString()).contains("\"termsAccepted\":true");
	}

	@Test
	void signupWithoutTermsAcceptanceIsRefused() throws Exception {
		String json = "{\"email\":\"" + EMAIL + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Ana\",\"acceptTerms\":false}";

		MvcResult result = newClient().post("/v1/auth/signup", json);

		assertThat(result.getResponse().getStatus()).isEqualTo(400);
		assertThat(jdbc.sql("SELECT count(*) FROM users").query(Integer.class).single()).isZero();
	}

	@Test
	void accountWithoutAcceptanceCanAcceptLater() throws Exception {
		ApiClient client = verifiedClient(EMAIL);
		client.post("/v1/auth/login", login(EMAIL, PASSWORD));
		jdbc.sql("UPDATE users SET terms_accepted_at = NULL, terms_version = NULL WHERE email = :e").param("e", EMAIL).update();
		assertThat(client.get("/v1/me").getResponse().getContentAsString()).contains("\"termsAccepted\":false");

		MvcResult accept = client.post("/v1/auth/terms", "{}");

		assertThat(accept.getResponse().getStatus()).isEqualTo(204);
		assertThat(client.get("/v1/me").getResponse().getContentAsString()).contains("\"termsAccepted\":true");
	}

	@Test
	void passwordIsStoredAsArgon2idHash() throws Exception {
		newClient().post("/v1/auth/signup", signup(EMAIL, PASSWORD));

		String stored = jdbc.sql("SELECT password_hash FROM users").query(String.class).single();
		assertThat(stored).startsWith("$argon2id$").doesNotContain(PASSWORD);
	}

	@Test
	void signupWithExistingEmailSaysTheAccountAlreadyExists() throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", signup(EMAIL, PASSWORD));

		MvcResult repeated = client.post("/v1/auth/signup", signup(EMAIL, "outra-senha-longa-2"));

		assertThat(repeated.getResponse().getStatus()).isEqualTo(409);
		assertThat(repeated.getResponse().getContentAsString()).contains("EMAIL_TAKEN");
		assertMailCount(1);
		assertThat(jdbc.sql("SELECT count(*) FROM users").query(Integer.class).single()).isEqualTo(1);
	}

	@Test
	void emailIsNormalizedToLowercase() throws Exception {
		newClient().post("/v1/auth/signup", signup("Ana@Example.COM", PASSWORD));

		assertThat(jdbc.sql("SELECT email FROM users").query(String.class).single()).isEqualTo(EMAIL);
	}

	@Test
	void signupRejectsShortPasswordAndInvalidEmail() throws Exception {
		MvcResult shortPassword = newClient().post("/v1/auth/signup", signup(EMAIL, "curta"));
		MvcResult badEmail = newClient().post("/v1/auth/signup", signup("nao-e-email", PASSWORD));

		assertThat(shortPassword.getResponse().getStatus()).isEqualTo(400);
		assertThat(badEmail.getResponse().getStatus()).isEqualTo(400);
		assertThat(shortPassword.getResponse().getContentAsString()).contains("VALIDATION_FAILED");
	}

	@Test
	void signupRejectsPasswordThatBreaksThePolicyButHasSixCharacters() throws Exception {
		MvcResult noSpecial = newClient().post("/v1/auth/signup", signup(EMAIL, "senha1"));
		MvcResult sequence = newClient().post("/v1/auth/signup", signup(EMAIL, "abc!x1"));

		assertThat(noSpecial.getResponse().getStatus()).isEqualTo(400);
		assertThat(noSpecial.getResponse().getContentAsString()).contains("PASSWORD_WEAK");
		assertThat(sequence.getResponse().getStatus()).isEqualTo(400);
		assertThat(sequence.getResponse().getContentAsString()).contains("PASSWORD_WEAK");
	}

	@Test
	void loginBeforeVerificationIsForbiddenEvenWithRightPassword() throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", signup(EMAIL, PASSWORD));

		MvcResult result = client.post("/v1/auth/login", login(EMAIL, PASSWORD));

		assertThat(result.getResponse().getStatus()).isEqualTo(403);
		assertThat(result.getResponse().getContentAsString()).contains("EMAIL_NOT_VERIFIED");
	}

	@Test
	void correctCodeConfirmsAccountAndWorksOnce() throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", signup(EMAIL, PASSWORD));
		String code = codeFrom(lastVerificationMail());

		assertThat(client.post("/v1/auth/verify-email", verifyBody(EMAIL, code))
				.getResponse().getStatus()).isEqualTo(204);
		MvcResult reused = client.post("/v1/auth/verify-email", verifyBody(EMAIL, code));
		assertThat(reused.getResponse().getStatus()).isEqualTo(400);
		assertThat(reused.getResponse().getContentAsString()).contains("CODE_INVALID");
	}

	@Test
	void wrongCodeIsRejectedAndFifthMissUsesUpTheCode() throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", signup(EMAIL, PASSWORD));
		String code = codeFrom(lastVerificationMail());
		String wrong = code.equals("000000") ? "111111" : "000000";

		for (int i = 0; i < 5; i++) {
			MvcResult miss = client.post("/v1/auth/verify-email", verifyBody(EMAIL, wrong));
			assertThat(miss.getResponse().getContentAsString()).contains("CODE_INVALID");
		}
		MvcResult afterLimit = client.post("/v1/auth/verify-email", verifyBody(EMAIL, code));

		assertThat(afterLimit.getResponse().getStatus()).isEqualTo(400);
		assertThat(jdbc.sql("SELECT email_verified_at IS NULL FROM users").query(Boolean.class).single()).isTrue();
	}

	@Test
	void codeOfAnotherAccountDoesNotVerifyThisOne() throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", signup(EMAIL, PASSWORD));
		String code = codeFrom(lastVerificationMail());
		client.post("/v1/auth/signup", signup("bia@example.com", PASSWORD));

		MvcResult result = client.post("/v1/auth/verify-email", verifyBody("bia@example.com", code));

		assertThat(result.getResponse().getStatus()).isEqualTo(400);
		assertThat(jdbc.sql("SELECT count(*) FROM users WHERE email_verified_at IS NULL").query(Integer.class).single())
				.isEqualTo(2);
	}

	@Test
	void resendInvalidatesThePreviousCodeAndSendsANewOne() throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", signup(EMAIL, PASSWORD));
		String first = codeFrom(lastVerificationMail());

		MvcResult resent = client.post("/v1/auth/resend-verification", "{\"email\":\"" + EMAIL + "\"}");
		String second = codeFrom(lastVerificationMail());

		assertThat(resent.getResponse().getStatus()).isEqualTo(202);
		assertMailCount(2);
		if (!first.equals(second)) {
			assertThat(client.post("/v1/auth/verify-email", verifyBody(EMAIL, first))
					.getResponse().getStatus()).isEqualTo(400);
		}
		assertThat(client.post("/v1/auth/verify-email", verifyBody(EMAIL, second))
				.getResponse().getStatus()).isEqualTo(204);
	}

	@Test
	void resendSendsNothingForUnknownOrVerifiedAccounts() throws Exception {
		ApiClient client = newClient();
		MvcResult unknown = client.post("/v1/auth/resend-verification", "{\"email\":\"ninguem@example.com\"}");
		verifiedClient(EMAIL);
		MvcResult verified = client.post("/v1/auth/resend-verification", "{\"email\":\"" + EMAIL + "\"}");

		assertThat(unknown.getResponse().getStatus()).isEqualTo(202);
		assertThat(verified.getResponse().getStatus()).isEqualTo(202);
		assertMailCount(1);
	}

	@Test
	void expiredVerificationTokenIsRejected() throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", signup(EMAIL, PASSWORD));
		String code = codeFrom(lastVerificationMail());
		jdbc.sql("UPDATE email_tokens SET expires_at = now() - interval '1 minute'").update();

		MvcResult result = client.post("/v1/auth/verify-email", verifyBody(EMAIL, code));

		assertThat(result.getResponse().getStatus()).isEqualTo(400);
	}

	@Test
	void loginSetsHttpOnlyCookiesAndMeReturnsTheUser() throws Exception {
		ApiClient client = verifiedClient(EMAIL);

		MvcResult result = client.post("/v1/auth/login", login(EMAIL, PASSWORD));

		assertThat(result.getResponse().getStatus()).isEqualTo(204);
		String session = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
				.filter(h -> h.startsWith(Cookies.SESSION + "="))
				.findFirst().orElseThrow();
		assertThat(session).contains("HttpOnly").contains("Secure").contains("SameSite=Strict");
		assertThat(client.hasCookie(Cookies.REFRESH)).isTrue();
		MvcResult me = client.get("/v1/me");
		assertThat(me.getResponse().getStatus()).isEqualTo(200);
		assertThat(me.getResponse().getContentAsString()).contains(EMAIL).contains("\"emailVerified\":true")
				.contains("\"createdAt\"");
	}

	@Test
	void meWithoutSessionIsUnauthorized() throws Exception {
		MvcResult result = newClient().get("/v1/me");

		assertThat(result.getResponse().getStatus()).isEqualTo(401);
		assertThat(result.getResponse().getContentAsString()).contains("UNAUTHENTICATED");
	}

	@Test
	void wrongPasswordSaysCredentialsDoNotMatch() throws Exception {
		ApiClient client = verifiedClient(EMAIL);

		MvcResult wrongPassword = client.post("/v1/auth/login", login(EMAIL, "senha-errada-123"));

		assertThat(wrongPassword.getResponse().getStatus()).isEqualTo(401);
		assertThat(wrongPassword.getResponse().getContentAsString()).contains("INVALID_CREDENTIALS");
	}

	@Test
	void unknownEmailSaysTheAccountWasNotFound() throws Exception {
		MvcResult unknown = newClient().post("/v1/auth/login", login("ninguem@example.com", PASSWORD));

		assertThat(unknown.getResponse().getStatus()).isEqualTo(404);
		assertThat(unknown.getResponse().getContentAsString()).contains("ACCOUNT_NOT_FOUND");
	}

	@Test
	void fifthFailedLoginLocksAccountEvenForRightPassword() throws Exception {
		ApiClient client = verifiedClient(EMAIL);
		for (int i = 0; i < 4; i++) {
			assertThat(client.post("/v1/auth/login", login(EMAIL, "senha-errada-123")).getResponse().getStatus())
					.isEqualTo(401);
		}

		MvcResult fifth = client.post("/v1/auth/login", login(EMAIL, "senha-errada-123"));
		MvcResult rightWhileLocked = client.post("/v1/auth/login", login(EMAIL, PASSWORD));

		assertThat(fifth.getResponse().getStatus()).isEqualTo(423);
		assertThat(fifth.getResponse().getContentAsString()).contains("ACCOUNT_LOCKED");
		assertThat(rightWhileLocked.getResponse().getStatus()).isEqualTo(423);
	}

	@Test
	void successfulLoginResetsFailureCount() throws Exception {
		ApiClient client = verifiedClient(EMAIL);
		for (int i = 0; i < 3; i++) {
			client.post("/v1/auth/login", login(EMAIL, "senha-errada-123"));
		}

		assertThat(client.post("/v1/auth/login", login(EMAIL, PASSWORD)).getResponse().getStatus()).isEqualTo(204);
		assertThat(jdbc.sql("SELECT failed_logins FROM users").query(Integer.class).single()).isZero();
	}

	@Test
	void refreshRotatesAndRetiresTheOldAccessToken() throws Exception {
		ApiClient client = verifiedClient(EMAIL);
		client.post("/v1/auth/login", login(EMAIL, PASSWORD));
		String oldAccess = client.cookie(Cookies.SESSION);

		MvcResult refreshed = client.post("/v1/auth/refresh", ANY_BODY);

		assertThat(refreshed.getResponse().getStatus()).isEqualTo(204);
		assertThat(client.cookie(Cookies.SESSION)).isNotEqualTo(oldAccess);
		assertThat(client.get("/v1/me").getResponse().getStatus()).isEqualTo(200);

		ApiClient withOldToken = newClient();
		withOldToken.setCookie(Cookies.SESSION, oldAccess);
		assertThat(withOldToken.get("/v1/me").getResponse().getStatus()).isEqualTo(401);
	}

	@Test
	void reusingARotatedRefreshTokenEndsTheSession() throws Exception {
		ApiClient client = verifiedClient(EMAIL);
		client.post("/v1/auth/login", login(EMAIL, PASSWORD));
		String firstRefresh = client.cookie(Cookies.REFRESH);
		assertThat(client.post("/v1/auth/refresh", ANY_BODY).getResponse().getStatus()).isEqualTo(204);

		// Um refresh já trocado aparece de novo (roubado): a sessão inteira cai.
		ApiClient replay = newClient();
		replay.setCookie(Cookies.CSRF, client.cookie(Cookies.CSRF));
		replay.setCookie(Cookies.REFRESH, firstRefresh);
		MvcResult reuse = replay.post("/v1/auth/refresh", ANY_BODY);

		assertThat(reuse.getResponse().getStatus()).isEqualTo(401);
		assertThat(reuse.getResponse().getContentAsString()).contains("SESSION_INVALID");
		assertThat(client.post("/v1/auth/refresh", ANY_BODY).getResponse().getStatus()).isEqualTo(401);
		assertThat(activeSessions()).isZero();
	}


	@Test
	void logoutEndsTheSessionAndClearsCookies() throws Exception {
		ApiClient client = verifiedClient(EMAIL);
		client.post("/v1/auth/login", login(EMAIL, PASSWORD));

		MvcResult logout = client.post("/v1/auth/logout", ANY_BODY);

		assertThat(logout.getResponse().getStatus()).isEqualTo(204);
		assertThat(client.hasCookie(Cookies.SESSION)).isFalse();
		assertThat(client.hasCookie(Cookies.REFRESH)).isFalse();
		assertThat(activeSessions()).isZero();
	}

	@Test
	void sixthLoginEvictsTheOldestSession() throws Exception {
		ApiClient oldest = verifiedClient(EMAIL);
		oldest.post("/v1/auth/login", login(EMAIL, PASSWORD));
		String oldestAccess = oldest.cookie(Cookies.SESSION);
		for (int i = 0; i < 4; i++) {
			newClient().post("/v1/auth/login", login(EMAIL, PASSWORD));
		}
		assertThat(activeSessions()).isEqualTo(5);

		newClient().post("/v1/auth/login", login(EMAIL, PASSWORD));

		assertThat(activeSessions()).isEqualTo(5);
		ApiClient evicted = newClient();
		evicted.setCookie(Cookies.SESSION, oldestAccess);
		assertThat(evicted.get("/v1/me").getResponse().getStatus()).isEqualTo(401);
	}

	private static String forgotBody(String email) {
		return "{\"email\":\"" + email + "\"}";
	}

	private static String resetBody(String email, String code, String newPassword) {
		return "{\"email\":\"" + email + "\",\"code\":\"" + code + "\",\"newPassword\":\"" + newPassword + "\"}";
	}

	@Test
	void forgotPasswordSendsCodeAndResetChangesThePassword() throws Exception {
		verifiedClient(EMAIL);

		MvcResult forgot = newClient().post("/v1/auth/forgot-password", forgotBody(EMAIL));
		String code = codeFrom(lastVerificationMail());
		MvcResult reset = newClient().post("/v1/auth/reset-password", resetBody(EMAIL, code, "nova-senha-longa-3"));

		assertThat(forgot.getResponse().getStatus()).isEqualTo(202);
		assertThat(lastVerificationMail().getSubject()).isEqualTo("Seu código para redefinir a senha do Hearthy");
		assertThat(plainTextOf(lastVerificationMail())).contains("http://localhost:8081/recuperar-senha");
		assertThat(reset.getResponse().getStatus()).isEqualTo(204);
		assertThat(newClient().post("/v1/auth/login", login(EMAIL, PASSWORD)).getResponse().getStatus()).isEqualTo(401);
		assertThat(newClient().post("/v1/auth/login", login(EMAIL, "nova-senha-longa-3")).getResponse().getStatus())
				.isEqualTo(204);
	}

	@Test
	void forgotPasswordForUnknownEmailSendsNothingAndSaysAccepted() throws Exception {
		MvcResult forgot = newClient().post("/v1/auth/forgot-password", forgotBody("ninguem@example.com"));

		assertThat(forgot.getResponse().getStatus()).isEqualTo(202);
		assertMailCount(0);
	}

	@Test
	void resetWithWrongCodeKeepsThePassword() throws Exception {
		verifiedClient(EMAIL);
		newClient().post("/v1/auth/forgot-password", forgotBody(EMAIL));
		String code = codeFrom(lastVerificationMail());
		String wrong = code.equals("000000") ? "111111" : "000000";

		MvcResult miss = newClient().post("/v1/auth/reset-password", resetBody(EMAIL, wrong, "nova-senha-longa-3"));

		assertThat(miss.getResponse().getStatus()).isEqualTo(400);
		assertThat(miss.getResponse().getContentAsString()).contains("CODE_INVALID");
		assertThat(newClient().post("/v1/auth/login", login(EMAIL, PASSWORD)).getResponse().getStatus()).isEqualTo(204);
	}

	@Test
	void resetCodeWorksOnlyOnce() throws Exception {
		verifiedClient(EMAIL);
		newClient().post("/v1/auth/forgot-password", forgotBody(EMAIL));
		String code = codeFrom(lastVerificationMail());
		newClient().post("/v1/auth/reset-password", resetBody(EMAIL, code, "nova-senha-longa-3"));

		MvcResult reused = newClient().post("/v1/auth/reset-password", resetBody(EMAIL, code, "outra-senha-longa-4"));

		assertThat(reused.getResponse().getStatus()).isEqualTo(400);
		assertThat(newClient().post("/v1/auth/login", login(EMAIL, "outra-senha-longa-4")).getResponse().getStatus())
				.isEqualTo(401);
	}

	@Test
	void resetEndsEverySessionOfTheAccount() throws Exception {
		ApiClient other = verifiedClient(EMAIL);
		other.post("/v1/auth/login", login(EMAIL, PASSWORD));
		String otherAccess = other.cookie(Cookies.SESSION);
		newClient().post("/v1/auth/forgot-password", forgotBody(EMAIL));
		String code = codeFrom(lastVerificationMail());

		newClient().post("/v1/auth/reset-password", resetBody(EMAIL, code, "nova-senha-longa-3"));

		assertThat(activeSessions()).isZero();
		ApiClient stale = newClient();
		stale.setCookie(Cookies.SESSION, otherAccess);
		assertThat(stale.get("/v1/me").getResponse().getStatus()).isEqualTo(401);
	}

	@Test
	void resetAlsoConfirmsTheEmail() throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", signup(EMAIL, PASSWORD));
		newClient().post("/v1/auth/forgot-password", forgotBody(EMAIL));
		String code = codeFrom(lastVerificationMail());

		newClient().post("/v1/auth/reset-password", resetBody(EMAIL, code, "nova-senha-longa-3"));

		assertThat(jdbc.sql("SELECT email_verified_at IS NOT NULL FROM users").query(Boolean.class).single()).isTrue();
	}

	@Test
	void resetRejectsShortNewPassword() throws Exception {
		verifiedClient(EMAIL);
		newClient().post("/v1/auth/forgot-password", forgotBody(EMAIL));
		String code = codeFrom(lastVerificationMail());

		MvcResult result = newClient().post("/v1/auth/reset-password", resetBody(EMAIL, code, "curta"));

		assertThat(result.getResponse().getStatus()).isEqualTo(400);
		assertThat(result.getResponse().getContentAsString()).contains("VALIDATION_FAILED");
	}

	private int activeSessions() {
		return jdbc.sql("SELECT count(*) FROM sessions WHERE revoked_at IS NULL").query(Integer.class).single();
	}

	@Test
	void unsafeRequestWithoutCsrfTokenIsForbidden() throws Exception {
		MvcResult result = newClient().postWithoutCsrf("/v1/auth/login", login(EMAIL, PASSWORD));

		assertThat(result.getResponse().getStatus()).isEqualTo(403);
		assertThat(result.getResponse().getContentAsString()).contains("CSRF_INVALID");
	}

	@Test
	void requestFromForeignOriginIsForbidden() throws Exception {
		ApiClient client = newClient();
		client.get("/v1/health");

		MvcResult result = client.postWithOrigin("/v1/auth/login", login(EMAIL, PASSWORD), "https://evil.example");

		assertThat(result.getResponse().getStatus()).isEqualTo(403);
		assertThat(result.getResponse().getContentAsString()).contains("ORIGIN_NOT_ALLOWED");
	}

	@Test
	void csrfCookieIsIssuedOnFirstVisit() throws Exception {
		ApiClient client = new ApiClient(mvc);

		MvcResult result = client.get("/v1/health");

		assertThat(result.getResponse().getHeaders(HttpHeaders.SET_COOKIE))
				.anyMatch(h -> h.startsWith(Cookies.CSRF + "=") && !h.contains("HttpOnly"));
		assertThat(client.hasCookie(Cookies.CSRF)).isTrue();
	}

	@Test
	void malformedJsonReturnsProblemDetails() throws Exception {
		MvcResult result = newClient().post("/v1/auth/login", "{nao-e-json");

		assertThat(result.getResponse().getStatus()).isEqualTo(400);
		assertThat(result.getResponse().getContentAsString()).contains("MALFORMED_REQUEST");
	}
}
