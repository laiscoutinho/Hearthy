package com.hearthy.analytics.internal;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
class AnalyticsService {

	private final AnalyticsRepository repository;

	AnalyticsService(AnalyticsRepository repository) {
		this.repository = repository;
	}

	void record(List<AnalyticsEvent> events) {
		events.forEach(repository::insert);
	}
}
