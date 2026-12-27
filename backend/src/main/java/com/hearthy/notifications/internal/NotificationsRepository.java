package com.hearthy.notifications.internal;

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

/** Consultas do módulo notifications. Todas parametrizadas e sempre filtradas pela pessoa dona. */
@Repository
class NotificationsRepository {

	record NotificationRow(UUID id, String type, String title, String body, UUID groupId, Instant readAt,
			Instant createdAt) {
	}

	record PreferenceRow(String type, String channel, boolean enabled) {
	}

	private final JdbcClient jdbc;

	NotificationsRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	void insert(UUID id, UUID userId, String type, String title, String body, UUID groupId, Instant now) {
		jdbc.sql("""
				INSERT INTO notifications (id, user_id, type, title, body, group_id, created_at)
				VALUES (:id, :userId, :type, :title, :body, :groupId, :now)
				""")
				.param("id", id).param("userId", userId).param("type", type).param("title", title)
				.param("body", body).param("groupId", groupId).param("now", ts(now))
				.update();
	}

	List<NotificationRow> list(UUID userId, boolean unreadOnly, Instant cursorAt, UUID cursorId, int limit) {
		return jdbc.sql("""
				SELECT id, type, title, body, group_id, read_at, created_at
				FROM notifications
				WHERE user_id = :userId
				  AND (NOT CAST(:unreadOnly AS boolean) OR read_at IS NULL)
				  AND (CAST(:cursorAt AS timestamptz) IS NULL
				       OR (created_at, id) < (CAST(:cursorAt AS timestamptz), CAST(:cursorId AS uuid)))
				ORDER BY created_at DESC, id DESC
				LIMIT :limit
				""")
				.param("userId", userId)
				.param("unreadOnly", unreadOnly)
				.param("cursorAt", cursorAt == null ? null : ts(cursorAt))
				.param("cursorId", cursorId)
				.param("limit", limit)
				.query(NotificationsRepository::row).list();
	}

	/** Marca como lida. Devolve false se a notificação não existe ou é de outra pessoa. */
	boolean markRead(UUID userId, UUID id, Instant now) {
		return jdbc.sql("""
				UPDATE notifications SET read_at = COALESCE(read_at, :now)
				WHERE id = :id AND user_id = :userId
				""")
				.param("now", ts(now)).param("id", id).param("userId", userId).update() == 1;
	}

	void markAllRead(UUID userId, Instant now) {
		jdbc.sql("UPDATE notifications SET read_at = :now WHERE user_id = :userId AND read_at IS NULL")
				.param("now", ts(now)).param("userId", userId).update();
	}

	Optional<NotificationRow> find(UUID userId, UUID id) {
		return jdbc.sql("""
				SELECT id, type, title, body, group_id, read_at, created_at
				FROM notifications WHERE id = :id AND user_id = :userId
				""")
				.param("id", id).param("userId", userId).query(NotificationsRepository::row).optional();
	}

	List<PreferenceRow> preferences(UUID userId) {
		return jdbc.sql("SELECT type, channel, enabled FROM notification_preferences WHERE user_id = :userId")
				.param("userId", userId)
				.query((rs, n) -> new PreferenceRow(rs.getString("type"), rs.getString("channel"),
						rs.getBoolean("enabled")))
				.list();
	}

	void deletePreferences(UUID userId) {
		jdbc.sql("DELETE FROM notification_preferences WHERE user_id = :userId").param("userId", userId).update();
	}

	void insertPreference(UUID userId, String type, String channel, boolean enabled) {
		jdbc.sql("""
				INSERT INTO notification_preferences (user_id, type, channel, enabled)
				VALUES (:userId, :type, :channel, :enabled)
				""")
				.param("userId", userId).param("type", type).param("channel", channel).param("enabled", enabled)
				.update();
	}

	private static NotificationRow row(ResultSet rs, int n) throws SQLException {
		return new NotificationRow(
				rs.getObject("id", UUID.class),
				rs.getString("type"),
				rs.getString("title"),
				rs.getString("body"),
				rs.getObject("group_id", UUID.class),
				instant(rs, "read_at"),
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
