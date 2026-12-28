package com.hearthy.analytics.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class AnalyticsRepository {

	private final JdbcClient jdbc;

	AnalyticsRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	void insert(AnalyticsEvent event) {
		jdbc.sql("""
				INSERT INTO analytics_events (kind, path, target, viewport_width, viewport_height, x_pct, y_pct, lang)
				VALUES (:kind, :path, :target, :viewportWidth, :viewportHeight, :xPct, :yPct, :lang)
				""")
				.param("kind", event.kind()).param("path", event.path()).param("target", event.target())
				.param("viewportWidth", event.viewportWidth()).param("viewportHeight", event.viewportHeight())
				.param("xPct", event.xPct()).param("yPct", event.yPct()).param("lang", event.lang())
				.update();
	}
}
