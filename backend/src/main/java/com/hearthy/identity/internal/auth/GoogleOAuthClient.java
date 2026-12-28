package com.hearthy.identity.internal.auth;

import com.hearthy.platform.ApiException;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Conversa com o Google (OpenID Connect, fluxo de código). Só esta classe fala com o Google,
 * para que os testes troquem um único bean.
 */
@Component
public class GoogleOAuthClient {

	static final String AUTHORIZATION_URI = "https://accounts.google.com/o/oauth2/v2/auth";
	static final String TOKEN_URI = "https://oauth2.googleapis.com/token";
	static final String USERINFO_URI = "https://openidconnect.googleapis.com/v1/userinfo";

	/** Dados que o Google devolve sobre a conta. {@code sub} é o identificador estável; o e-mail pode mudar. */
	public record Profile(String sub, String email, boolean emailVerified, String name) {
	}

	private final String clientId;
	private final String clientSecret;
	private final String redirectUri;
	private final RestClient rest = RestClient.create();

	public GoogleOAuthClient(@Value("${hearthy.google.client-id:}") String clientId,
			@Value("${hearthy.google.client-secret:}") String clientSecret,
			@Value("${hearthy.google.redirect-uri:}") String redirectUri) {
		this.clientId = clientId;
		this.clientSecret = clientSecret;
		this.redirectUri = redirectUri;
	}

	/** Endereço para onde o navegador vai. O {@code state} amarra a volta ao navegador que começou o login. */
	public String authorizationUrl(String state) {
		return UriComponentsBuilder.fromUriString(AUTHORIZATION_URI)
				.queryParam("client_id", clientId)
				.queryParam("redirect_uri", redirectUri)
				.queryParam("response_type", "code")
				.queryParam("scope", "openid email profile")
				.queryParam("state", state)
				.queryParam("prompt", "select_account")
				.encode()
				.build()
				.toUriString();
	}

	/** Troca o código por token e lê o perfil. Falha de rede ou resposta inesperada vira GOOGLE_UNAVAILABLE. */
	public Profile exchange(String code) {
		try {
			MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
			form.add("code", code);
			form.add("client_id", clientId);
			form.add("client_secret", clientSecret);
			form.add("redirect_uri", redirectUri);
			form.add("grant_type", "authorization_code");
			Map<?, ?> token = rest.post().uri(TOKEN_URI)
					.contentType(MediaType.APPLICATION_FORM_URLENCODED)
					.body(form)
					.retrieve()
					.body(Map.class);
			String accessToken = token == null ? null : (String) token.get("access_token");
			if (accessToken == null) {
				throw unavailable();
			}
			Map<?, ?> info = rest.get().uri(USERINFO_URI)
					.headers(headers -> headers.setBearerAuth(accessToken))
					.retrieve()
					.body(Map.class);
			if (info == null || info.get("sub") == null || info.get("email") == null) {
				throw unavailable();
			}
			return new Profile(
					String.valueOf(info.get("sub")),
					String.valueOf(info.get("email")),
					Boolean.TRUE.equals(info.get("email_verified")),
					info.get("name") == null ? null : String.valueOf(info.get("name")));
		} catch (RestClientException error) {
			throw unavailable();
		}
	}

	private static ApiException unavailable() {
		return new ApiException(HttpStatus.BAD_GATEWAY, "GOOGLE_UNAVAILABLE",
				"Não conseguimos falar com o Google agora. Tente de novo.");
	}
}
