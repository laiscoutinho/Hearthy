package com.hearthy.platform;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Rotas do navegador (CORS) e respostas de erro de rota no formato Problem Details. */
class ApiRoutesIntegrationTest extends IntegrationTest {

	private static final String FRONTEND = "http://localhost:8081";

	@Test
	void preflightFromAllowedOriginIsAcceptedWithCredentials() throws Exception {
		MvcResult result = mvc.perform(MockMvcRequestBuilders.options("/v1/auth/login")
				.header(HttpHeaders.ORIGIN, FRONTEND)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type,x-csrf-token")).andReturn();

		assertThat(result.getResponse().getStatus()).isEqualTo(200);
		assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isEqualTo(FRONTEND);
		assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS)).isEqualTo("true");
	}

	@Test
	void actualRequestFromAllowedOriginCarriesCorsHeaders() throws Exception {
		MvcResult result = mvc.perform(MockMvcRequestBuilders.get("/v1/health")
				.header(HttpHeaders.ORIGIN, FRONTEND)).andReturn();

		assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isEqualTo(FRONTEND);
	}

	@Test
	void originOutsideAllowListGetsNoCorsHeader() throws Exception {
		MvcResult result = mvc.perform(MockMvcRequestBuilders.get("/v1/health")
				.header(HttpHeaders.ORIGIN, "https://site-estranho.example")).andReturn();

		assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isNull();
	}

	@Test
	void unknownRouteAnswersProblemDetailsNotFound() throws Exception {
		MvcResult result = mvc.perform(MockMvcRequestBuilders.get("/v1/nao-existe")).andReturn();

		assertThat(result.getResponse().getStatus()).isEqualTo(404);
		assertThat(result.getResponse().getContentType()).startsWith("application/problem+json");
		assertThat(JsonPath.<String>read(result.getResponse().getContentAsString(), "$.code")).isEqualTo("NOT_FOUND");
	}

	@Test
	void wrongMethodAnswersProblemDetailsMethodNotAllowed() throws Exception {
		// /v1/auth/logout só aceita POST.
		MvcResult result = mvc.perform(MockMvcRequestBuilders.get("/v1/auth/logout")).andReturn();

		assertThat(result.getResponse().getStatus()).isEqualTo(405);
		assertThat(JsonPath.<String>read(result.getResponse().getContentAsString(), "$.code"))
				.isEqualTo("METHOD_NOT_ALLOWED");
	}
}
