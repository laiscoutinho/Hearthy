package com.hearthy.groups.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

class GroupOrderIntegrationTest extends IntegrationTest {

	private String createGroup(ApiClient client, String name) throws Exception {
		MvcResult result = client.post("/v1/groups", "{\"name\":\"" + name + "\",\"kind\":\"FRIENDS\"}");
		assertThat(result.getResponse().getStatus()).isEqualTo(201);
		return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
	}

	private List<String> listedIds(ApiClient client) throws Exception {
		MvcResult result = client.get("/v1/groups?limit=50");
		return JsonPath.read(result.getResponse().getContentAsString(), "$.data[*].id");
	}

	@Test
	void savedOrderIsReturnedByTheList() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String first = createGroup(ana, "Primeiro");
		String second = createGroup(ana, "Segundo");

		MvcResult saved = ana.put("/v1/groups/order", "{\"groupIds\":[\"" + second + "\",\"" + first + "\"]}");

		assertThat(saved.getResponse().getStatus()).isEqualTo(204);
		assertThat(listedIds(ana)).containsExactly(second, first);
	}

	@Test
	void orderIsPerUserAndSurvivesANewSession() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String first = createGroup(ana, "Primeiro");
		String second = createGroup(ana, "Segundo");
		ana.put("/v1/groups/order", "{\"groupIds\":[\"" + second + "\",\"" + first + "\"]}");

		ApiClient again = newClient();
		again.post("/v1/auth/login", "{\"email\":\"ana@example.com\",\"password\":\"" + PASSWORD + "\"}");

		assertThat(listedIds(again)).containsExactly(second, first);
	}

	@Test
	void groupsNotInTheSavedOrderGoLastNewestFirst() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		// Plano Grátis permite dois grupos: a ordem salva traz só um deles para frente.
		String first = createGroup(ana, "Primeiro");
		String second = createGroup(ana, "Segundo");

		ana.put("/v1/groups/order", "{\"groupIds\":[\"" + second + "\"]}");

		assertThat(listedIds(ana)).containsExactly(second, first);
	}

	@Test
	void orderIgnoresGroupsTheUserIsNotAMemberOf() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String anaGroup = createGroup(ana, "Da Ana");
		String brunoGroup = createGroup(bruno, "Do Bruno");

		ana.put("/v1/groups/order", "{\"groupIds\":[\"" + brunoGroup + "\",\"" + anaGroup + "\"]}");

		assertThat(listedIds(ana)).containsExactly(anaGroup);
	}

	@Test
	void orderRequiresASession() throws Exception {
		MvcResult result = newClient().put("/v1/groups/order", "{\"groupIds\":[]}");

		assertThat(result.getResponse().getStatus()).isEqualTo(401);
	}
}
