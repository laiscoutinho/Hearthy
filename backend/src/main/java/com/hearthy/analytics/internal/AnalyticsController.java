package com.hearthy.analytics.internal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Recebe lotes de eventos anônimos do site. Público: quem não aceitou não envia nada. */
@Validated
@RestController
@RequestMapping("/v1/analytics")
class AnalyticsController {

	private final AnalyticsService analytics;

	AnalyticsController(AnalyticsService analytics) {
		this.analytics = analytics;
	}

	@PostMapping("/events")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void record(@Valid @RequestBody EventBatch batch) {
		analytics.record(batch.events());
	}

	record EventBatch(@NotNull @Size(min = 1, max = 50) List<@Valid AnalyticsEvent> events) {
	}
}
