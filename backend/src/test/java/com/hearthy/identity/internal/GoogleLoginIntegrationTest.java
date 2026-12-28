package com.hearthy.identity.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.hearthy.identity.internal.auth.GoogleAuthController;
import com.hearthy.identity.internal.auth.GoogleOAuthClient;
import com.hearthy.platform.Cookies;
import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class GoogleLoginIntegrationTest extends IntegrationTest {

	@MockitoBean
	GoogleOAuthClient google;

	private static final String FRONT = "http://localhost:8081";

	private void googleReturns(String sub, String email, boolean verified, String name) {
		when(google.authorizationUrl(anyString()))
				.thenReturn("https://accounts.google.com/o/oauth2/v2/auth?state=teste");
		when(google.exchange("codigo-teste"))
				.thenReturn(new GoogleOAuthClient.Profile(sub, email, verified, name));
	}

	/** Começa o login como o navegador faria e devolve o estado que o Google ecoaria de volta. */
	private String start(ApiClient browser) throws Exception {
		var result = browser.get("/v1/auth/google/start");
		assertThat(result.getResponse().getStatus()).isEqualTo(302);
		assertThat(result.getResponse().getRedirectedUrl()).startsWith("https://accounts.google.com/");
		assertThat(browser.hasCookie(GoogleAuthController.STATE_COOKIE)).isTrue();
		return browser.cookie(GoogleAuthController.STATE_COOKIE);
	}

	@Test
	void startRedirectsToGoogleWithStateCookie() throws Exception {
		googleReturns("sub-1", "ana@example.com", true, "Ana");
		ApiClient browser = newClient();
		start(browser);
		assertThat(browser.cookie(GoogleAuthController.STATE_COOKIE)).isNotBlank();
	}

	@Test
	void newGoogleAccountIsCreatedVerifiedWithoutTermsAndGetsASession() throws Exception {
		googleReturns("sub-1", "Ana@Example.com", true, "Ana Silva");
		ApiClient browser = newClient();
		String state = start(browser);

		var result = browser.get("/v1/auth/google/callback?code=codigo-teste&state=" + state);

		assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FRONT + "/inicio");
		assertThat(browser.hasCookie(Cookies.SESSION)).isTrue();
		assertThat(browser.hasCookie(Cookies.REFRESH)).isTrue();
		var user = jdbc.sql("SELECT email, password_hash, email_verified_at, terms_accepted_at FROM users").query().singleRow();
		assertThat(user.get("email")).isEqualTo("ana@example.com");
		assertThat(user.get("password_hash")).isNull();
		assertThat(user.get("email_verified_at")).isNotNull();
		assertThat(user.get("terms_accepted_at")).isNull();
		assertThat(browser.get("/v1/me").getResponse().getStatus()).isEqualTo(200);
	}

	@Test
	void returningGoogleUserIsRecognizedBySubEvenIfEmailChanged() throws Exception {
		googleReturns("sub-1", "ana@example.com", true, "Ana");
		ApiClient first = newClient();
		first.get("/v1/auth/google/callback?code=codigo-teste&state=" + start(first));

		googleReturns("sub-1", "ana.nova@example.com", true, "Ana");
		ApiClient again = newClient();
		String state = start(again);
		again.get("/v1/auth/google/callback?code=codigo-teste&state=" + state);

		assertThat(jdbc.sql("SELECT count(*) FROM users").query(Long.class).single()).isEqualTo(1L);
		assertThat(again.hasCookie(Cookies.SESSION)).isTrue();
	}

	@Test
	void verifiedLocalAccountWithSameEmailIsLinked() throws Exception {
		verifiedClient("ana@example.com", "Ana");
		googleReturns("sub-1", "ana@example.com", true, "Ana");
		ApiClient browser = newClient();
		browser.get("/v1/auth/google/callback?code=codigo-teste&state=" + start(browser));

		assertThat(jdbc.sql("SELECT count(*) FROM users").query(Long.class).single()).isEqualTo(1L);
		assertThat(jdbc.sql("SELECT count(*) FROM user_google_accounts").query(Long.class).single()).isEqualTo(1L);
		assertThat(browser.hasCookie(Cookies.SESSION)).isTrue();
	}

	@Test
	void unverifiedLocalAccountIsNotTakenOver() throws Exception {
		ApiClient local = newClient();
		local.post("/v1/auth/signup", "{\"email\":\"ana@example.com\",\"password\":\"" + PASSWORD
				+ "\",\"displayName\":\"Ana\",\"acceptTerms\":true}");
		googleReturns("sub-1", "ana@example.com", true, "Ana");
		ApiClient browser = newClient();
		var result = browser.get("/v1/auth/google/callback?code=codigo-teste&state=" + start(browser));

		assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FRONT + "/entrar?erro=GOOGLE_ACCOUNT_UNVERIFIED");
		assertThat(browser.hasCookie(Cookies.SESSION)).isFalse();
		assertThat(jdbc.sql("SELECT count(*) FROM user_google_accounts").query(Long.class).single()).isEqualTo(0L);
	}

	@Test
	void googleEmailNotVerifiedIsRefused() throws Exception {
		googleReturns("sub-1", "ana@example.com", false, "Ana");
		ApiClient browser = newClient();
		var result = browser.get("/v1/auth/google/callback?code=codigo-teste&state=" + start(browser));

		assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FRONT + "/entrar?erro=GOOGLE_EMAIL_NOT_VERIFIED");
		assertThat(browser.hasCookie(Cookies.SESSION)).isFalse();
	}

	@Test
	void callbackWithWrongOrMissingStateIsRefused() throws Exception {
		googleReturns("sub-1", "ana@example.com", true, "Ana");
		ApiClient browser = newClient();
		start(browser);
		var result = browser.get("/v1/auth/google/callback?code=codigo-teste&state=outro");

		assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FRONT + "/entrar?erro=GOOGLE_STATE_INVALID");
		assertThat(browser.hasCookie(Cookies.SESSION)).isFalse();
	}

	@Test
	void cancelledLoginReturnsToLoginWithoutSession() throws Exception {
		googleReturns("sub-1", "ana@example.com", true, "Ana");
		ApiClient browser = newClient();
		start(browser);
		var result = browser.get("/v1/auth/google/callback?error=access_denied");

		assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FRONT + "/entrar?erro=GOOGLE_CANCELLED");
	}

	@Test
	void googleOnlyAccountAnswersPasswordLoginAsWrongPassword() throws Exception {
		googleReturns("sub-1", "ana@example.com", true, "Ana");
		ApiClient browser = newClient();
		browser.get("/v1/auth/google/callback?code=codigo-teste&state=" + start(browser));

		var result = newClient().post("/v1/auth/login",
				"{\"email\":\"ana@example.com\",\"password\":\"" + PASSWORD + "\"}");
		assertThat(result.getResponse().getStatus()).isEqualTo(401);
	}
}
