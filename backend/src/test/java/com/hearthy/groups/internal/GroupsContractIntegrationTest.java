package com.hearthy.groups.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** Contrato de edição do grupo (PATCH parcial) e formato da lista de convites ({@code data}). */
class GroupsContractIntegrationTest extends IntegrationTest {

	private static String text(MvcResult result, String path) throws Exception {
		return JsonPath.read(result.getResponse().getContentAsString(), path);
	}

	private static int status(MvcResult result) {
		return result.getResponse().getStatus();
	}

	private String createGroupWithDescription(ApiClient admin) throws Exception {
		MvcResult created = admin.post("/v1/groups",
				"{\"name\":\"Casa\",\"description\":\"Nosso cantinho\",\"kind\":\"COUPLE\"}");
		assertThat(status(created)).isEqualTo(201);
		return text(created, "$.id");
	}

	@Test
	void patchWithoutDescriptionKeepsTheCurrentOne() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createGroupWithDescription(ana);

		MvcResult result = ana.patch("/v1/groups/" + id, "{\"name\":\"Casa nova\"}");

		assertThat(status(result)).isEqualTo(200);
		assertThat(text(result, "$.name")).isEqualTo("Casa nova");
		assertThat(text(result, "$.description")).isEqualTo("Nosso cantinho");
	}

	@Test
	void patchWithEmptyDescriptionClearsIt() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createGroupWithDescription(ana);

		MvcResult result = ana.patch("/v1/groups/" + id, "{\"name\":\"Casa\",\"description\":\"  \"}");

		assertThat(status(result)).isEqualTo(200);
		assertThat(result.getResponse().getContentAsString()).contains("\"description\":null");
	}

	@Test
	void patchWithNewDescriptionReplacesIt() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createGroupWithDescription(ana);

		MvcResult result = ana.patch("/v1/groups/" + id, "{\"name\":\"Casa\",\"description\":\"Outra vez\"}");

		assertThat(text(result, "$.description")).isEqualTo("Outra vez");
	}

	@Test
	void invitesListIsWrappedInData() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		MvcResult created = ana.post("/v1/groups",
				"{\"name\":\"Casa\",\"kind\":\"COUPLE\",\"visibility\":\"PUBLIC\"}");
		String id = text(created, "$.id");
		assertThat(status(ana.post("/v1/groups/" + id + "/invites", "{}"))).isEqualTo(201);

		MvcResult result = ana.get("/v1/groups/" + id + "/invites");

		assertThat(status(result)).isEqualTo(200);
		assertThat(text(result, "$.data[0].token")).isNotBlank();
	}
}
