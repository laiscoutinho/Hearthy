package com.hearthy.groups.internal.onboarding;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Estado do onboarding por pessoa. Consultas parametrizadas. */
@Repository
public class OnboardingRepository {

	public record OnboardingRow(String purpose, Instant completedAt) {
	}

	private final JdbcClient jdbc;

	public OnboardingRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public Optional<OnboardingRow> find(UUID userId) {
		return jdbc.sql("SELECT purpose, completed_at FROM onboarding_states WHERE user_id = :id")
				.param("id", userId)
				.query((rs, n) -> new OnboardingRow(rs.getString("purpose"),
						toInstant(rs.getObject("completed_at", OffsetDateTime.class))))
				.optional();
	}

	public void saveAnswer(UUID userId, String purpose, Instant now) {
		jdbc.sql("""
				INSERT INTO onboarding_states (user_id, purpose, updated_at)
				VALUES (:id, :purpose, :now)
				ON CONFLICT (user_id) DO UPDATE SET purpose = EXCLUDED.purpose, updated_at = EXCLUDED.updated_at
				""")
				.param("id", userId).param("purpose", purpose).param("now", ts(now))
				.update();
	}

	public void markCompleted(UUID userId, Instant now) {
		jdbc.sql("""
				INSERT INTO onboarding_states (user_id, completed_at, updated_at)
				VALUES (:id, :now, :now)
				ON CONFLICT (user_id) DO UPDATE SET completed_at = EXCLUDED.completed_at, updated_at = EXCLUDED.updated_at
				""")
				.param("id", userId).param("now", ts(now))
				.update();
	}

	private static OffsetDateTime ts(Instant instant) {
		return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
	}

	private static Instant toInstant(OffsetDateTime value) {
		return value == null ? null : value.toInstant();
	}
}
