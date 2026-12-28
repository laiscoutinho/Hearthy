package com.hearthy.groups.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

class PlanIntegrationTest extends IntegrationTest {

	private int createGroup(ApiClient client, String name) throws Exception {
		return client.post("/v1/groups", "{\"name\":\"" + name + "\",\"kind\":\"FRIENDS\"}")
				.getResponse().getStatus();
	}

	@Test
	void newAccountsStartOnTheFreePlan() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult me = ana.get("/v1/me");

		assertThat(JsonPath.<String>read(me.getResponse().getContentAsString(), "$.planKey")).isEqualTo("GRATIS");
	}

	@Test
	void freePlanStopsAtTwoCreatedGroups() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		assertThat(createGroup(ana, "Um")).isEqualTo(201);
		assertThat(createGroup(ana, "Dois")).isEqualTo(201);
		assertThat(createGroup(ana, "Três")).isEqualTo(409);
	}

	@Test
	void theStoredPlanDecidesTheLimit() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		jdbc.sql("UPDATE users SET plan_key = 'CHAMA' WHERE email = 'ana@example.com'").update();

		for (int i = 1; i <= 3; i++) {
			assertThat(createGroup(ana, "Grupo " + i)).isEqualTo(201);
		}
		MvcResult me = ana.get("/v1/me");
		assertThat(JsonPath.<String>read(me.getResponse().getContentAsString(), "$.planKey")).isEqualTo("CHAMA");
	}

	@Test
	void planStatusCountsCreatedGroupsAgainstTheLimit() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		createGroup(ana, "Um");

		MvcResult result = ana.get("/v1/groups/plan");

		String body = result.getResponse().getContentAsString();
		assertThat(JsonPath.<String>read(body, "$.planKey")).isEqualTo("GRATIS");
		assertThat(JsonPath.<Integer>read(body, "$.createdGroups")).isEqualTo(1);
		assertThat(JsonPath.<Integer>read(body, "$.createdLimit")).isEqualTo(2);
		assertThat(JsonPath.<Integer>read(body, "$.totalLimit")).isEqualTo(5);
	}

	@Test
	void unknownStoredPlanFallsBackToFree() {
		assertThat(PlanLimits.of("NAO_EXISTE")).isEqualTo(PlanLimits.GRATIS);
		assertThat(PlanLimits.of(null)).isEqualTo(PlanLimits.GRATIS);
	}
}
