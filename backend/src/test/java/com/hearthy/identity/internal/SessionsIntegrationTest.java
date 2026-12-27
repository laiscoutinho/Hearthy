package com.hearthy.identity.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** Sessões da conta: listar, marcar a atual e encerrar uma sessão de outro dispositivo. */
class SessionsIntegrationTest extends IntegrationTest {

	private static String text(MvcResult result, String path) throws Exception {
		return JsonPath.read(result.getResponse().getContentAsString(), path);
	}

	private static int status(MvcResult result) {
		return result.getResponse().getStatus();
	}

	@Test
	void listsActiveSessionsAndMarksTheCurrentOne() throws Exception {
		ApiClient celular = verifiedClient("ana@example.com", "Ana"); // primeira sessão
		ApiClient notebook = newClient();
		assertThat(status(notebook.post("/v1/auth/login",
				"{\"email\":\"ana@example.com\",\"password\":\"" + PASSWORD + "\"}"))).isEqualTo(204);

		MvcResult result = celular.get("/v1/auth/sessions");

		assertThat(status(result)).isEqualTo(200);
		String json = result.getResponse().getContentAsString();
		assertThat(JsonPath.<List<Object>>read(json, "$.data")).hasSize(2);
		assertThat(JsonPath.<List<Object>>read(json, "$.data[?(@.current == true)]")).hasSize(1);
	}

	@Test
	void revokingAnotherSessionLogsItOutAndKeepsThisOne() throws Exception {
		ApiClient celular = verifiedClient("ana@example.com", "Ana");
		ApiClient notebook = newClient();
		notebook.post("/v1/auth/login", "{\"email\":\"ana@example.com\",\"password\":\"" + PASSWORD + "\"}");
		List<String> outras = JsonPath.read(celular.get("/v1/auth/sessions").getResponse().getContentAsString(),
				"$.data[?(@.current == false)].id");
		String outraSessao = outras.get(0);

		MvcResult revoked = celular.delete("/v1/auth/sessions/" + outraSessao);

		assertThat(status(revoked)).isEqualTo(204);
		assertThat(status(notebook.get("/v1/me"))).isEqualTo(401);
		assertThat(status(celular.get("/v1/me"))).isEqualTo(200);
		assertThat(status(celular.get("/v1/auth/sessions"))).isEqualTo(200);
	}

	@Test
	void revokingAnUnknownSessionAnswersNotFound() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.delete("/v1/auth/sessions/00000000-0000-0000-0000-000000000000");

		assertThat(status(result)).isEqualTo(404);
		assertThat(text(result, "$.code")).isEqualTo("SESSION_NOT_FOUND");
	}

	@Test
	void sessionsRequireSignIn() throws Exception {
		MvcResult result = newClient().get("/v1/auth/sessions");

		assertThat(status(result)).isEqualTo(401);
		assertThat(text(result, "$.code")).isEqualTo("UNAUTHENTICATED");
	}
}
