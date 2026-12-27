package com.hearthy.identity.internal;

import com.hearthy.platform.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AuthService {

	static final String PURPOSE_VERIFY_EMAIL = "VERIFY_EMAIL";

	private static final Logger log = LoggerFactory.getLogger(AuthService.class);

	/** Resposta de login para conta inexistente, para que o tempo de resposta não revele a conta. */
	private final String dummyPasswordHash;
	private final IdentityRepository repository;
	private final PasswordHasher hasher;
	private final EmailSender emailSender;
	private final IdentityProperties properties;
	private final Clock clock;
	private final String frontendUrl;

	AuthService(IdentityRepository repository, PasswordHasher hasher, EmailSender emailSender,
			IdentityProperties properties, Clock clock,
			@Value("${hearthy.web.frontend-url}") String frontendUrl) {
		this.repository = repository;
		this.hasher = hasher;
		this.emailSender = emailSender;
		this.properties = properties;
		this.clock = clock;
		this.frontendUrl = frontendUrl;
		this.dummyPasswordHash = hasher.hash(Tokens.generate());
	}

	/**
	 * Cadastro. A resposta é a mesma existindo ou não o e-mail, então o chamador não sabe se a conta já existia.
	 * Se o envio do e-mail falhar, a conta fica criada; o usuário pede reenvio.
	 */
	void signup(String rawEmail, String password, String displayName) {
		String email = normalizeEmail(rawEmail);
		Instant now = clock.instant();
		UUID userId = UUID.randomUUID();
		boolean created = repository.insertUser(userId, email, hasher.hash(password), displayName.trim(), now);
		if (created) {
			sendVerification(userId, email, displayName.trim(), now);
		}
	}

	/** Reenvio. Igual ao cadastro: sem revelar a conta, e só manda e-mail se ainda falta confirmar. */
	void resendVerification(String rawEmail) {
		Instant now = clock.instant();
		repository.findUserByEmail(normalizeEmail(rawEmail))
				.filter(user -> user.emailVerifiedAt() == null)
				.ifPresent(user -> sendVerification(user.id(), user.email(), user.displayName(), now));
	}

	/** Inutiliza tokens anteriores, gera um novo e envia. Falha de SMTP vai para o log, não para o cliente. */
	private void sendVerification(UUID userId, String email, String displayName, Instant now) {
		repository.invalidateEmailTokens(userId, PURPOSE_VERIFY_EMAIL, now);
		String token = Tokens.generate();
		repository.insertEmailToken(UUID.randomUUID(), userId, PURPOSE_VERIFY_EMAIL, Tokens.hash(token),
				now.plus(properties.verificationTtl()), now);
		try {
			emailSender.sendEmailVerification(email, displayName, frontendUrl + "/verificar-email?token=" + token);
		} catch (MailException error) {
			log.warn("Falha ao enviar e-mail de verificação para a conta {}", userId, error);
		}
	}

	@Transactional
	void verifyEmail(String token) {
		Instant now = clock.instant();
		UUID userId = repository.consumeEmailToken(Tokens.hash(token), PURPOSE_VERIFY_EMAIL, now)
				.orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "TOKEN_INVALID",
						"Este link é inválido ou já expirou."));
		repository.markEmailVerified(userId, now);
	}

	TokenPair login(String rawEmail, String password) {
		String email = normalizeEmail(rawEmail);
		Instant now = clock.instant();
		Optional<IdentityRepository.UserRow> found = repository.findUserByEmail(email);
		if (found.isEmpty()) {
			hasher.matches(password, dummyPasswordHash);
			throw invalidCredentials();
		}
		IdentityRepository.UserRow user = found.get();
		if (isLocked(user, now)) {
			throw accountLocked();
		}
		if (!hasher.matches(password, user.passwordHash())) {
			int failures = user.failedLogins() + 1;
			boolean lock = failures >= properties.maxFailedLogins();
			repository.updateFailedLogins(user.id(), lock ? 0 : failures,
					lock ? now.plus(properties.lockDuration()) : null, now);
			if (lock) {
				throw accountLocked();
			}
			throw invalidCredentials();
		}
		repository.updateFailedLogins(user.id(), 0, null, now);
		if (user.emailVerifiedAt() == null) {
			throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
					"Confirme seu e-mail antes de entrar.");
		}
		return createSession(user.id(), now);
	}

	/**
	 * Troca o refresh por um par novo. Reusar um refresh já trocado encerra a sessão.
	 * Sem transação de propósito: a revogação precisa persistir mesmo quando a exceção é lançada.
	 */
	TokenPair refresh(String refreshToken) {
		Instant now = clock.instant();
		String hash = Tokens.hash(refreshToken);
		IdentityRepository.SessionRow session = repository.findSessionByRefreshHash(hash)
				.orElseThrow(AuthService::sessionInvalid);
		if (session.revokedAt() != null || !session.refreshExpiresAt().isAfter(now)) {
			throw sessionInvalid();
		}
		if (hash.equals(session.previousRefreshHash())) {
			repository.revokeSession(session.id(), now);
			throw sessionInvalid();
		}
		TokenPair pair = newPair(now);
		boolean rotated = repository.rotate(session.id(), hash, Tokens.hash(pair.accessToken()),
				pair.accessExpiresAt(), Tokens.hash(pair.refreshToken()), pair.refreshExpiresAt());
		if (!rotated) {
			repository.revokeSession(session.id(), now);
			throw sessionInvalid();
		}
		return pair;
	}

	void logout(String accessToken, String refreshToken) {
		Instant now = clock.instant();
		if (accessToken != null) {
			repository.revokeSessionByToken(Tokens.hash(accessToken), now);
		}
		if (refreshToken != null) {
			repository.revokeSessionByToken(Tokens.hash(refreshToken), now);
		}
	}

	List<IdentityRepository.SessionView> listSessions(UUID userId, String accessToken) {
		String currentHash = accessToken == null ? "" : Tokens.hash(accessToken);
		return repository.listActiveSessions(userId, currentHash, clock.instant());
	}

	void revokeSession(UUID userId, UUID sessionId) {
		if (!repository.revokeUserSession(userId, sessionId, clock.instant())) {
			throw new ApiException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "Sessão não encontrada.");
		}
	}

	Optional<CurrentUser> currentUser(String accessToken) {
		return repository.findCurrentUser(Tokens.hash(accessToken), clock.instant())
				.map(user -> new CurrentUser(user.id(), user.email(), user.displayName(),
						user.emailVerifiedAt() != null, user.createdAt()));
	}

	private TokenPair createSession(UUID userId, Instant now) {
		repository.revokeAllButNewestActive(userId, properties.maxSessions() - 1, now);
		TokenPair pair = newPair(now);
		repository.insertSession(UUID.randomUUID(), userId, Tokens.hash(pair.accessToken()), pair.accessExpiresAt(),
				Tokens.hash(pair.refreshToken()), pair.refreshExpiresAt(), now);
		return pair;
	}

	private TokenPair newPair(Instant now) {
		return new TokenPair(Tokens.generate(), now.plus(properties.accessTtl()),
				Tokens.generate(), now.plus(properties.refreshTtl()));
	}

	private boolean isLocked(IdentityRepository.UserRow user, Instant now) {
		return user.lockedUntil() != null && user.lockedUntil().isAfter(now);
	}

	private static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private static ApiException invalidCredentials() {
		return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "E-mail ou senha inválidos.");
	}

	private static ApiException accountLocked() {
		return new ApiException(HttpStatus.LOCKED, "ACCOUNT_LOCKED",
				"Conta temporariamente bloqueada por excesso de tentativas. Tente de novo mais tarde.");
	}

	private static ApiException sessionInvalid() {
		return new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_INVALID", "Sua sessão expirou. Entre de novo.");
	}

	record TokenPair(String accessToken, Instant accessExpiresAt, String refreshToken, Instant refreshExpiresAt) {
	}
}
