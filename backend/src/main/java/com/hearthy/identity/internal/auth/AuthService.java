package com.hearthy.identity.internal.auth;

import com.hearthy.identity.internal.IdentityRepository;
import com.hearthy.identity.internal.IdentityProperties;
import com.hearthy.identity.internal.password.PasswordHasher;
import com.hearthy.identity.internal.password.PasswordPolicy;
import com.hearthy.identity.internal.session.CurrentUser;
import com.hearthy.identity.internal.session.Tokens;
import com.hearthy.identity.internal.email.EmailSender;

import com.hearthy.platform.ApiException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	public static final String PURPOSE_VERIFY_EMAIL = "VERIFY_EMAIL";
	public static final String PURPOSE_PASSWORD_RESET = "PASSWORD_RESET";
	public static final int MAX_CODE_ATTEMPTS = 5;
	/** Versão dos Termos de uso e da Política de privacidade que o aceite registra. Mudar o texto muda esta versão. */
	public static final String TERMS_VERSION = "2026-12-28";

	private static final Logger log = LoggerFactory.getLogger(AuthService.class);

	/** Resposta de login para conta inexistente, para que o tempo de resposta não revele a conta. */
	private final String dummyPasswordHash;
	private final IdentityRepository repository;
	private final PasswordHasher hasher;
	private final EmailSender emailSender;
	private final IdentityProperties properties;
	private final Clock clock;

	public AuthService(IdentityRepository repository, PasswordHasher hasher, EmailSender emailSender,
			IdentityProperties properties, Clock clock) {
		this.repository = repository;
		this.hasher = hasher;
		this.emailSender = emailSender;
		this.properties = properties;
		this.clock = clock;
		this.dummyPasswordHash = hasher.hash(Tokens.generate());
	}

	/**
	 * Cadastro. Com e-mail já cadastrado responde 409 EMAIL_TAKEN, para a tela avisar que a conta já existe.
	 * Se o envio do e-mail falhar, a conta fica criada; o usuário pede reenvio.
	 */
	public void signup(String rawEmail, String password, String displayName) {
		requireStrongPassword(password);
		String email = normalizeEmail(rawEmail);
		Instant now = clock.instant();
		UUID userId = UUID.randomUUID();
		boolean created = repository.insertUser(userId, email, hasher.hash(password), displayName.trim(), now);
		if (!created) {
			throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN",
					"Este e-mail já tem uma conta. Entre ou recupere sua senha.");
		}
		// O cadastro só existe com o aceite (o controller exige acceptTerms=true).
		repository.acceptTerms(userId, TERMS_VERSION, now);
		sendVerification(userId, email, displayName.trim(), now);
	}

	/** Senha fraca responde 400 PASSWORD_WEAK. A tela mostra quais regras faltam (ver PasswordPolicy). */
	private static void requireStrongPassword(String password) {
		if (!PasswordPolicy.accepts(password)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_WEAK",
					"A senha não atende às regras: mínimo de 6 caracteres, letras, números, caractere especial e sem sequências como 123 ou abc.");
		}
	}

	/** Reenvio. Igual ao cadastro: sem revelar a conta, e só manda e-mail se ainda falta confirmar. */
	public void resendVerification(String rawEmail) {
		Instant now = clock.instant();
		repository.findUserByEmail(normalizeEmail(rawEmail))
				.filter(user -> user.emailVerifiedAt() == null)
				.ifPresent(user -> sendVerification(user.id(), user.email(), user.displayName(), now));
	}

	/**
	 * Pedido de troca de senha. Sem revelar a conta: a resposta é a mesma existindo ou não o e-mail,
	 * e o código só é gerado para conta existente.
	 */
	public void requestPasswordReset(String rawEmail) {
		Instant now = clock.instant();
		repository.findUserByEmail(normalizeEmail(rawEmail))
				.ifPresent(user -> sendPasswordReset(user, now));
	}

	/**
	 * Troca a senha com o código recebido por e-mail. Errado, vencido ou de conta inexistente: CODE_INVALID.
	 * Ao trocar, encerra todas as sessões da conta. Provar o código prova o e-mail, então a conta fica confirmada.
	 * noRollbackFor: a contagem de tentativas precisa ser gravada mesmo quando a exceção é lançada.
	 */
	@Transactional(noRollbackFor = ApiException.class)
	public void resetPassword(String rawEmail, String code, String newPassword) {
		Instant now = clock.instant();
		IdentityRepository.UserRow user = repository.findUserByEmail(normalizeEmail(rawEmail))
				.orElseThrow(AuthService::codeInvalid);
		checkCode(user.id(), PURPOSE_PASSWORD_RESET, code, now);
		requireStrongPassword(newPassword);
		repository.updatePasswordHash(user.id(), hasher.hash(newPassword), now);
		repository.updateFailedLogins(user.id(), 0, null, now);
		repository.revokeAllSessions(user.id(), now);
		repository.markEmailVerified(user.id(), now);
	}

	/** Inutiliza códigos anteriores, gera um novo e envia. Falha de SMTP vai para o log, não para o cliente. */
	private void sendVerification(UUID userId, String email, String displayName, Instant now) {
		String code = issueCode(userId, PURPOSE_VERIFY_EMAIL, now);
		try {
			emailSender.sendEmailVerification(email, displayName, code, properties.verificationTtl());
		} catch (MailException error) {
			log.warn("Falha ao enviar e-mail de verificação para a conta {}", userId, error);
		}
	}

	private void sendPasswordReset(IdentityRepository.UserRow user, Instant now) {
		String code = issueCode(user.id(), PURPOSE_PASSWORD_RESET, now);
		try {
			emailSender.sendPasswordReset(user.email(), user.displayName(), code, properties.verificationTtl());
		} catch (MailException error) {
			log.warn("Falha ao enviar e-mail de troca de senha para a conta {}", user.id(), error);
		}
	}

	/** Inutiliza os códigos pendentes do mesmo propósito e grava um novo. Devolve o código em texto, só para o e-mail. */
	private String issueCode(UUID userId, String purpose, Instant now) {
		repository.invalidateEmailTokens(userId, purpose, now);
		String code = Tokens.verificationCode();
		repository.insertEmailToken(UUID.randomUUID(), userId, purpose, codeHash(userId, code),
				now.plus(properties.verificationTtl()), now);
		return code;
	}

	/**
	 * Confirma o e-mail com o código. Conta inexistente ou já confirmada recebe a mesma resposta de código inválido.
	 * noRollbackFor: a contagem de tentativas precisa ser gravada mesmo quando a exceção é lançada.
	 */
	@Transactional(noRollbackFor = ApiException.class)
	public void verifyEmail(String rawEmail, String code) {
		Instant now = clock.instant();
		IdentityRepository.UserRow user = repository.findUserByEmail(normalizeEmail(rawEmail))
				.filter(found -> found.emailVerifiedAt() == null)
				.orElseThrow(AuthService::codeInvalid);
		checkCode(user.id(), PURPOSE_VERIFY_EMAIL, code, now);
		repository.markEmailVerified(user.id(), now);
	}

	/**
	 * Compara o código com o ativo da conta. Errar conta uma tentativa; no limite o código é inutilizado.
	 * Acertar inutiliza o código, para ele funcionar uma vez só.
	 */
	private void checkCode(UUID userId, String purpose, String code, Instant now) {
		IdentityRepository.EmailCodeRow active = repository.findActiveEmailCode(userId, purpose, now)
				.orElseThrow(AuthService::codeInvalid);
		if (active.attempts() >= MAX_CODE_ATTEMPTS || !active.tokenHash().equals(codeHash(userId, code))) {
			repository.registerFailedEmailCode(active.id(), MAX_CODE_ATTEMPTS, now);
			throw codeInvalid();
		}
		repository.markEmailCodeUsed(active.id(), now);
	}

	/** Hash do código ligado ao usuário. O código tem só 6 dígitos, então o hash puro seria fácil de desfazer. */
	private static String codeHash(UUID userId, String code) {
		return Tokens.hash(userId + ":" + code);
	}

	private static ApiException codeInvalid() {
		return new ApiException(HttpStatus.BAD_REQUEST, "CODE_INVALID", "Código inválido ou expirado.");
	}

	/**
	 * Entrada. Conta inexistente responde 404 ACCOUNT_NOT_FOUND, para a tela avisar. Senha errada segue
	 * como INVALID_CREDENTIALS, sem revelar se o e-mail existe por esse caminho.
	 */
	public TokenPair login(String rawEmail, String password) {
		String email = normalizeEmail(rawEmail);
		Instant now = clock.instant();
		Optional<IdentityRepository.UserRow> found = repository.findUserByEmail(email);
		if (found.isEmpty()) {
			hasher.matches(password, dummyPasswordHash);
			throw new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND",
					"Não encontramos uma conta com este e-mail.");
		}
		IdentityRepository.UserRow user = found.get();
		if (isLocked(user, now)) {
			throw accountLocked();
		}
		// Conta criada pelo Google não tem senha: entrar com senha responde como senha errada.
		if (user.passwordHash() == null || !hasher.matches(password, user.passwordHash())) {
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
	public TokenPair refresh(String refreshToken) {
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

	public void logout(String accessToken, String refreshToken) {
		Instant now = clock.instant();
		if (accessToken != null) {
			repository.revokeSessionByToken(Tokens.hash(accessToken), now);
		}
		if (refreshToken != null) {
			repository.revokeSessionByToken(Tokens.hash(refreshToken), now);
		}
	}

	public List<IdentityRepository.SessionView> listSessions(UUID userId, String accessToken) {
		String currentHash = accessToken == null ? "" : Tokens.hash(accessToken);
		return repository.listActiveSessions(userId, currentHash, clock.instant());
	}

	public void revokeSession(UUID userId, UUID sessionId) {
		if (!repository.revokeUserSession(userId, sessionId, clock.instant())) {
			throw new ApiException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "Sessão não encontrada.");
		}
	}

	public Optional<CurrentUser> currentUser(String accessToken) {
		return repository.findCurrentUser(Tokens.hash(accessToken), clock.instant())
				.map(user -> new CurrentUser(user.id(), user.email(), user.displayName(),
						user.emailVerifiedAt() != null, user.createdAt(), user.termsAcceptedAt() != null,
						user.backgroundKey(), user.avatarUpdatedAt(), user.planKey()));
	}

	/** Registra o aceite dos termos na versão atual. Chamado no cadastro e pela tela de aceite. */
	public void acceptTerms(UUID userId) {
		repository.acceptTerms(userId, TERMS_VERSION, clock.instant());
	}

	/** Abre sessão para a conta já autenticada por outro meio (login com Google). */
	public TokenPair openSession(UUID userId) {
		return createSession(userId, clock.instant());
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

	public record TokenPair(String accessToken, Instant accessExpiresAt, String refreshToken, Instant refreshExpiresAt) {
	}
}
