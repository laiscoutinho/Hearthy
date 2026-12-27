package com.hearthy.groups.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** Onboarding: resposta, conclusão com primeiro grupo, pular, repetir e acesso. */
class OnboardingIntegrationTest extends IntegrationTest {

	private static String text(MvcResult result, String path) throws Exception {
		Object value = JsonPath.read(result.getResponse().getContentAsString(), path);
		return String.valueOf(value);
	}

	private static int status(MvcResult result) {
		return result.getResponse().getStatus();
	}

	@Test
	void newUserStartsNotCompleted() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.get("/v1/me/onboarding");

		assertThat(status(result)).isEqualTo(200);
		assertThat(text(result, "$.completed")).isEqualTo("false");
		assertThat(JsonPath.<Object>read(result.getResponse().getContentAsString(), "$.purpose")).isNull();
	}

	@Test
	void answerThenCompleteCreatesTheFirstGroupFromTheTemplate() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		assertThat(status(ana.put("/v1/me/onboarding", "{\"purpose\":\"COUPLE\"}"))).isEqualTo(200);

		MvcResult done = ana.post("/v1/me/onboarding/complete", "{}");

		assertThat(status(done)).isEqualTo(200);
		assertThat(text(done, "$.onboarding.completed")).isEqualTo("true");
		assertThat(text(done, "$.group.kind")).isEqualTo("COUPLE");
		assertThat(text(done, "$.group.name")).isEqualTo("Nosso cantinho");
	}

	@Test
	void completeWithGroupNameUsesTheGivenName() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ana.put("/v1/me/onboarding", "{\"purpose\":\"FRIENDS\"}");

		MvcResult done = ana.post("/v1/me/onboarding/complete", "{\"groupName\":\"Turma da faculdade\"}");

		assertThat(status(done)).isEqualTo(200);
		assertThat(text(done, "$.group.name")).isEqualTo("Turma da faculdade");
		assertThat(text(done, "$.group.kind")).isEqualTo("FRIENDS");
	}

	@Test
	void skippingCompletesWithoutCreatingAGroup() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult done = ana.post("/v1/me/onboarding/complete", "{\"createFirstGroup\":false}");

		assertThat(status(done)).isEqualTo(200);
		assertThat(text(done, "$.onboarding.completed")).isEqualTo("true");
		assertThat(JsonPath.<Object>read(done.getResponse().getContentAsString(), "$.group")).isNull();
		assertThat(text(ana.get("/v1/groups"), "$.data.length()")).isEqualTo("0");
	}

	@Test
	void completingTwiceIsConflict() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ana.post("/v1/me/onboarding/complete", "{\"createFirstGroup\":false}");

		MvcResult again = ana.post("/v1/me/onboarding/complete", "{\"createFirstGroup\":false}");

		assertThat(status(again)).isEqualTo(409);
		assertThat(text(again, "$.code")).isEqualTo("ONBOARDING_ALREADY_COMPLETED");
	}

	@Test
	void invalidPurposeIsRejected() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.put("/v1/me/onboarding", "{\"purpose\":\"OUTRO\"}");

		assertThat(status(result)).isEqualTo(400);
	}

	@Test
	void templatesArePublic() throws Exception {
		ApiClient visitor = newClient();

		MvcResult result = visitor.get("/v1/group-templates");

		assertThat(status(result)).isEqualTo(200);
		assertThat(text(result, "$.data.length()")).isEqualTo("2");
	}

	@Test
	void onboardingRequiresSession() throws Exception {
		MvcResult result = newClient().get("/v1/me/onboarding");

		assertThat(status(result)).isEqualTo(401);
	}
}
