package com.hearthy.identity.internal.auth;

import com.hearthy.identity.internal.IdentityRepository;
import com.hearthy.platform.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Decide qual conta recebe o login com Google. Regras (docs/decisoes.md, login com Google):
 * 1. Vínculo pelo sub do Google, se já houve login com esta conta antes.
 * 2. Senão, conta local com o mesmo e-mail só é vinculada se a conta local já estiver confirmada.
 *    Conta local não confirmada não é tomada, para ninguém pré-cadastrar o e-mail de outra pessoa.
 * 3. Senão, cria conta nova já confirmada (o Google confirmou o e-mail). Os termos ficam para a tela de aceite.
 */
@Service
public class GoogleLoginService {

	private static final int NAME_MAX = 60;

	private final GoogleOAuthClient google;
	private final IdentityRepository repository;
	private final AuthService authService;
	private final Clock clock;

	public GoogleLoginService(GoogleOAuthClient google, IdentityRepository repository, AuthService authService,
			Clock clock) {
		this.google = google;
		this.repository = repository;
		this.authService = authService;
		this.clock = clock;
	}

	@Transactional
	public AuthService.TokenPair signIn(String code) {
		GoogleOAuthClient.Profile profile = google.exchange(code);
		if (!profile.emailVerified()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "GOOGLE_EMAIL_NOT_VERIFIED",
					"O Google não confirmou este e-mail. Confirme no Google e tente de novo.");
		}
		String email = profile.email().trim().toLowerCase(java.util.Locale.ROOT);
		Instant now = clock.instant();

		Optional<IdentityRepository.UserRow> linked = repository.findUserByGoogleSub(profile.sub());
		if (linked.isPresent()) {
			return authService.openSession(linked.get().id());
		}

		UUID userId;
		Optional<IdentityRepository.UserRow> sameEmail = repository.findUserByEmail(email);
		if (sameEmail.isPresent()) {
			IdentityRepository.UserRow local = sameEmail.get();
			if (local.emailVerifiedAt() == null) {
				throw new ApiException(HttpStatus.CONFLICT, "GOOGLE_ACCOUNT_UNVERIFIED",
						"Já existe uma conta com este e-mail que ainda não foi confirmada. Confirme o e-mail e entre de novo.");
			}
			userId = local.id();
		} else {
			userId = UUID.randomUUID();
			if (!repository.insertGoogleUser(userId, email, displayName(profile, email), now)) {
				// Corrida: outra requisição criou a conta com este e-mail entre a consulta e a inserção.
				throw new ApiException(HttpStatus.CONFLICT, "GOOGLE_RETRY", "Tente entrar com o Google de novo.");
			}
		}
		repository.linkGoogleAccount(userId, profile.sub(), email, now);
		return authService.openSession(userId);
	}

	/** Nome do Google, ou a parte antes do @ quando o Google não informa. Limitado ao tamanho do cadastro. */
	private static String displayName(GoogleOAuthClient.Profile profile, String email) {
		String name = profile.name() == null ? "" : profile.name().trim();
		if (name.length() < 2) {
			name = email.substring(0, email.indexOf('@'));
		}
		return name.length() > NAME_MAX ? name.substring(0, NAME_MAX) : name;
	}
}
