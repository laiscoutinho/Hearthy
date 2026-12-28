package com.hearthy.analytics.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import org.junit.jupiter.api.Test;

class AnalyticsIntegrationTest extends IntegrationTest {

	private static final String CLICK = "{\"kind\":\"click\",\"path\":\"/inicio\",\"target\":\"button.submit\","
			+ "\"viewportWidth\":1280,\"viewportHeight\":720,\"xPct\":42.5,\"yPct\":10,\"lang\":\"pt-BR\"}";

	private ApiClient visitor() throws Exception {
		ApiClient client = new ApiClient(mvc);
		client.get("/v1/health");
		return client;
	}

	private long count() {
		return jdbc.sql("SELECT count(*) FROM analytics_events").query(Long.class).single();
	}

	private static String batch(String... events) {
		return "{\"events\":[" + String.join(",", events) + "]}";
	}

	@Test
	void guardaLoteAnonimoDeCliquesEPaginas() throws Exception {
		ApiClient client = visitor();
		String pageview = "{\"kind\":\"pageview\",\"path\":\"/inicio\",\"lang\":\"pt-BR\"}";

		int status = client.post("/v1/analytics/events", batch(pageview, CLICK)).getResponse().getStatus();

		assertThat(status).isEqualTo(204);
		assertThat(count()).isEqualTo(2);
		assertThat(jdbc.sql("SELECT count(*) FROM analytics_events WHERE target = 'button.submit' AND x_pct = 42.50")
				.query(Long.class).single()).isEqualTo(1);
	}

	@Test
	void recusaCaminhoComDadoPessoal() throws Exception {
		ApiClient client = visitor();
		String withEmail = "{\"kind\":\"pageview\",\"path\":\"/convite/ana@exemplo.com\"}";

		int status = client.post("/v1/analytics/events", batch(withEmail)).getResponse().getStatus();

		assertThat(status).isEqualTo(400);
		assertThat(count()).isZero();
	}

	@Test
	void recusaAlvoComTextoDigitado() throws Exception {
		ApiClient client = visitor();
		String typed = "{\"kind\":\"click\",\"path\":\"/entrar\",\"target\":\"ana@exemplo.com\"}";

		int status = client.post("/v1/analytics/events", batch(typed)).getResponse().getStatus();

		assertThat(status).isEqualTo(400);
		assertThat(count()).isZero();
	}

	@Test
	void recusaLoteAcimaDoLimite() throws Exception {
		ApiClient client = visitor();
		String many = batch(java.util.Collections.nCopies(51, CLICK).toArray(new String[0]));

		int status = client.post("/v1/analytics/events", many).getResponse().getStatus();

		assertThat(status).isEqualTo(400);
		assertThat(count()).isZero();
	}
}
