package com.hearthy.identity.internal;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Consultas do módulo identity. Todas parametrizadas; nenhuma concatena valor do usuário. */
@Repository
public class IdentityRepository {

	public record UserRow(UUID id, String email, String passwordHash, String displayName,
			Instant emailVerifiedAt, int failedLogins, Instant lockedUntil, Instant createdAt) {
	}

	public record SessionRow(UUID id, UUID userId, Instant refreshExpiresAt, String previousRefreshHash, Instant revokedAt) {
	}

	private final JdbcClient jdbc;

	public IdentityRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public record SessionView(UUID id, Instant createdAt, boolean current) {
	}

	/** Sessões ativas do usuário, da mais recente à mais antiga. {@code current} marca a sessão desta requisição. */
	public List<SessionView> listActiveSessions(UUID userId, String currentAccessHash, Instant now) {
		return jdbc.sql("""
				SELECT id, created_at, (access_token_hash = :current) AS current
				FROM sessions
				WHERE user_id = :userId AND revoked_at IS NULL AND refresh_expires_at > :now
				ORDER BY created_at DESC
				""")
				.param("userId", userId)
				.param("current", currentAccessHash)
				.param("now", ts(now))
				.query((rs, n) -> new SessionView(
						rs.getObject("id", UUID.class),
						instant(rs, "created_at"),
						rs.getBoolean("current")))
				.list();
	}

	/** Encerra uma sessão ativa do próprio usuário. Falso se ela não existe ou já está encerrada. */
	public boolean revokeUserSession(UUID userId, UUID sessionId, Instant now) {
		return jdbc.sql("""
				UPDATE sessions SET revoked_at = :now
				WHERE id = :sessionId AND user_id = :userId AND revoked_at IS NULL AND refresh_expires_at > :now
				""")
				.param("sessionId", sessionId)
				.param("userId", userId)
				.param("now", ts(now))
				.update() > 0;
	}

	/** Insere a conta. Devolve false se o e-mail já existe, sem erro, para não revelar a existência. */
	public boolean insertUser(UUID id, String email, String passwordHash, String displayName, Instant now) {
		int rows = jdbc.sql("""
				INSERT INTO users (id, email, password_hash, display_name, created_at, updated_at)
				VALUES (:id, :email, :passwordHash, :displayName, :now, :now)
				ON CONFLICT (email) DO NOTHING
				""")
				.param("id", id)
				.param("email", email)
				.param("passwordHash", passwordHash)
				.param("displayName", displayName)
				.param("now", ts(now))
				.update();
		return rows == 1;
	}

	public Optional<UserRow> findUserByEmail(String email) {
		return jdbc.sql("""
				SELECT id, email, password_hash, display_name, email_verified_at, failed_logins, locked_until, created_at
				FROM users WHERE email = :email
				""")
				.param("email", email)
				.query(IdentityRepository::userRow)
				.optional();
	}

	public void insertEmailToken(UUID id, UUID userId, String purpose, String tokenHash, Instant expiresAt, Instant now) {
		jdbc.sql("""
				INSERT INTO email_tokens (id, user_id, purpose, token_hash, expires_at, created_at)
				VALUES (:id, :userId, :purpose, :tokenHash, :expiresAt, :now)
				""")
				.param("id", id)
				.param("userId", userId)
				.param("purpose", purpose)
				.param("tokenHash", tokenHash)
				.param("expiresAt", ts(expiresAt))
				.param("now", ts(now))
				.update();
	}

	/** Inutiliza os tokens pendentes do mesmo propósito, usado ao reenviar o e-mail. */
	public void invalidateEmailTokens(UUID userId, String purpose, Instant now) {
		jdbc.sql("""
				UPDATE email_tokens SET used_at = :now
				WHERE user_id = :userId AND purpose = :purpose AND used_at IS NULL
				""")
				.param("now", ts(now))
				.param("userId", userId)
				.param("purpose", purpose)
				.update();
	}

	/** Código ativo do usuário: não usado, ainda no prazo. Só existe um por vez, pois reenviar inutiliza os anteriores. */
	public Optional<EmailCodeRow> findActiveEmailCode(UUID userId, String purpose, Instant now) {
		return jdbc.sql("""
				SELECT id, token_hash, attempts FROM email_tokens
				WHERE user_id = :userId AND purpose = :purpose AND used_at IS NULL AND expires_at > :now
				ORDER BY created_at DESC
				LIMIT 1
				""")
				.param("userId", userId)
				.param("purpose", purpose)
				.param("now", ts(now))
				.query((rs, n) -> new EmailCodeRow(rs.getObject("id", UUID.class),
						rs.getString("token_hash"), rs.getInt("attempts")))
				.optional();
	}

	/** Conta um código errado. Ao chegar ao limite, o código é inutilizado. */
	public void registerFailedEmailCode(UUID id, int maxAttempts, Instant now) {
		jdbc.sql("""
				UPDATE email_tokens
				SET attempts = attempts + 1,
				    used_at = CASE WHEN attempts + 1 >= :maxAttempts THEN :now ELSE used_at END
				WHERE id = :id
				""")
				.param("id", id)
				.param("maxAttempts", maxAttempts)
				.param("now", ts(now))
				.update();
	}

	public void markEmailCodeUsed(UUID id, Instant now) {
		jdbc.sql("UPDATE email_tokens SET used_at = :now WHERE id = :id")
				.param("id", id)
				.param("now", ts(now))
				.update();
	}

	public record EmailCodeRow(UUID id, String tokenHash, int attempts) {
	}

	public void markEmailVerified(UUID userId, Instant now) {
		jdbc.sql("""
				UPDATE users SET email_verified_at = COALESCE(email_verified_at, :now), updated_at = :now
				WHERE id = :id
				""")
				.param("now", ts(now))
				.param("id", userId)
				.update();
	}

	public void updateFailedLogins(UUID userId, int failedLogins, Instant lockedUntil, Instant now) {
		jdbc.sql("""
				UPDATE users SET failed_logins = :failed, locked_until = :lockedUntil, updated_at = :now
				WHERE id = :id
				""")
				.param("failed", failedLogins)
				.param("lockedUntil", lockedUntil == null ? null : ts(lockedUntil))
				.param("now", ts(now))
				.param("id", userId)
				.update();
	}

	public void insertSession(UUID id, UUID userId, String accessHash, Instant accessExpiresAt,
			String refreshHash, Instant refreshExpiresAt, Instant now) {
		jdbc.sql("""
				INSERT INTO sessions (id, user_id, access_token_hash, access_expires_at,
				                      refresh_token_hash, refresh_expires_at, created_at)
				VALUES (:id, :userId, :accessHash, :accessExpiresAt, :refreshHash, :refreshExpiresAt, :now)
				""")
				.param("id", id)
				.param("userId", userId)
				.param("accessHash", accessHash)
				.param("accessExpiresAt", ts(accessExpiresAt))
				.param("refreshHash", refreshHash)
				.param("refreshExpiresAt", ts(refreshExpiresAt))
				.param("now", ts(now))
				.update();
	}

	/** Encerra as sessões ativas mais antigas, mantendo só as {@code keep} mais recentes. */
	public void revokeAllButNewestActive(UUID userId, int keep, Instant now) {
		jdbc.sql("""
				UPDATE sessions SET revoked_at = :now
				WHERE id IN (
				    SELECT id FROM sessions
				    WHERE user_id = :userId AND revoked_at IS NULL AND refresh_expires_at > :now
				    ORDER BY created_at DESC
				    OFFSET :keep
				)
				""")
				.param("now", ts(now))
				.param("userId", userId)
				.param("keep", keep)
				.update();
	}

	public Optional<UserRow> findCurrentUser(String accessHash, Instant now) {
		return jdbc.sql("""
				SELECT u.id, u.email, u.password_hash, u.display_name, u.email_verified_at,
				       u.failed_logins, u.locked_until, u.created_at
				FROM sessions s JOIN users u ON u.id = s.user_id
				WHERE s.access_token_hash = :accessHash AND s.access_expires_at > :now AND s.revoked_at IS NULL
				""")
				.param("accessHash", accessHash)
				.param("now", ts(now))
				.query(IdentityRepository::userRow)
				.optional();
	}

	/** Sessão cujo refresh atual ou anterior é o informado. */
	public Optional<SessionRow> findSessionByRefreshHash(String refreshHash) {
		return jdbc.sql("""
				SELECT id, user_id, refresh_expires_at, previous_refresh_token_hash, revoked_at
				FROM sessions
				WHERE refresh_token_hash = :hash OR previous_refresh_token_hash = :hash
				""")
				.param("hash", refreshHash)
				.query((rs, n) -> new SessionRow(
						rs.getObject("id", UUID.class),
						rs.getObject("user_id", UUID.class),
						instant(rs, "refresh_expires_at"),
						rs.getString("previous_refresh_token_hash"),
						instant(rs, "revoked_at")))
				.optional();
	}

	/** Troca os tokens só se o refresh atual ainda for o informado. Falso se outra requisição ganhou. */
	public boolean rotate(UUID sessionId, String expectedRefreshHash, String accessHash, Instant accessExpiresAt,
			String refreshHash, Instant refreshExpiresAt) {
		int rows = jdbc.sql("""
				UPDATE sessions
				SET access_token_hash = :accessHash, access_expires_at = :accessExpiresAt,
				    previous_refresh_token_hash = refresh_token_hash,
				    refresh_token_hash = :refreshHash, refresh_expires_at = :refreshExpiresAt
				WHERE id = :id AND refresh_token_hash = :expected AND revoked_at IS NULL
				""")
				.param("accessHash", accessHash)
				.param("accessExpiresAt", ts(accessExpiresAt))
				.param("refreshHash", refreshHash)
				.param("refreshExpiresAt", ts(refreshExpiresAt))
				.param("id", sessionId)
				.param("expected", expectedRefreshHash)
				.update();
		return rows == 1;
	}

	/** Troca o hash da senha. Quem chama é responsável por encerrar as sessões existentes. */
	public void updatePasswordHash(UUID userId, String passwordHash, Instant now) {
		jdbc.sql("UPDATE users SET password_hash = :hash, updated_at = :now WHERE id = :id")
				.param("hash", passwordHash)
				.param("now", ts(now))
				.param("id", userId)
				.update();
	}

	/** Encerra todas as sessões ativas da conta, usado ao trocar a senha. */
	public void revokeAllSessions(UUID userId, Instant now) {
		jdbc.sql("UPDATE sessions SET revoked_at = :now WHERE user_id = :userId AND revoked_at IS NULL")
				.param("now", ts(now))
				.param("userId", userId)
				.update();
	}

	public void revokeSession(UUID sessionId, Instant now) {
		jdbc.sql("UPDATE sessions SET revoked_at = :now WHERE id = :id AND revoked_at IS NULL")
				.param("now", ts(now))
				.param("id", sessionId)
				.update();
	}

	/** Encerra a sessão que tem o token informado como acesso ou refresh (atual ou anterior). */
	public void revokeSessionByToken(String tokenHash, Instant now) {
		jdbc.sql("""
				UPDATE sessions SET revoked_at = :now
				WHERE revoked_at IS NULL
				  AND (access_token_hash = :hash OR refresh_token_hash = :hash OR previous_refresh_token_hash = :hash)
				""")
				.param("now", ts(now))
				.param("hash", tokenHash)
				.update();
	}

	private static UserRow userRow(ResultSet rs, int n) throws SQLException {
		return new UserRow(
				rs.getObject("id", UUID.class),
				rs.getString("email"),
				rs.getString("password_hash"),
				rs.getString("display_name"),
				instant(rs, "email_verified_at"),
				rs.getInt("failed_logins"),
				instant(rs, "locked_until"),
				instant(rs, "created_at"));
	}

	private static Instant instant(ResultSet rs, String column) throws SQLException {
		OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
		return value == null ? null : value.toInstant();
	}

	private static OffsetDateTime ts(Instant instant) {
		return instant.atOffset(ZoneOffset.UTC);
	}
}
