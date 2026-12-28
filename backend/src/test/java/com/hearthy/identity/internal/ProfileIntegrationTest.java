package com.hearthy.identity.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

class ProfileIntegrationTest extends IntegrationTest {

	private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0};
	private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
	private static final byte[] TEXT = "isto não é uma imagem".getBytes(java.nio.charset.StandardCharsets.UTF_8);

	private static int status(MvcResult result) {
		return result.getResponse().getStatus();
	}

	private static String code(MvcResult result) throws Exception {
		return JsonPath.read(result.getResponse().getContentAsString(), "$.code");
	}

	private static String meField(ApiClient client, String path) throws Exception {
		MvcResult me = client.get("/v1/me");
		Object value = JsonPath.read(me.getResponse().getContentAsString(), path);
		return value == null ? null : value.toString();
	}

	@Test
	void newAccountStartsWithBeachBackground() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		assertThat(meField(ana, "$.backgroundKey")).isEqualTo("PRAIA");
		assertThat(meField(ana, "$.avatarUpdatedAt")).isNull();
	}

	@Test
	void backgroundChoiceIsPersistedToTheAccount() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		assertThat(status(ana.put("/v1/me/background", "{\"backgroundKey\":\"FLORESTA\"}"))).isEqualTo(204);

		// Outra sessão (outro navegador) vê a mesma escolha: ela está na conta, não no navegador.
		ApiClient again = newClient();
		again.post("/v1/auth/login", "{\"email\":\"ana@example.com\",\"password\":\"" + PASSWORD + "\"}");
		assertThat(meField(again, "$.backgroundKey")).isEqualTo("FLORESTA");
	}

	@Test
	void unknownBackgroundIsValidationError() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.put("/v1/me/background", "{\"backgroundKey\":\"MARTE\"}");

		assertThat(status(result)).isEqualTo(400);
		assertThat(meField(ana, "$.backgroundKey")).isEqualTo("PRAIA");
	}

	@Test
	void displayNameCanBeChanged() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		assertThat(status(ana.patch("/v1/me", "{\"displayName\":\"  Aninha  \"}"))).isEqualTo(204);

		assertThat(meField(ana, "$.displayName")).isEqualTo("Aninha");
	}

	@Test
	void blankDisplayNameIsRejected() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.patch("/v1/me", "{\"displayName\":\"   \"}");

		assertThat(status(result)).isEqualTo(400);
		assertThat(meField(ana, "$.displayName")).isEqualTo("Ana");
	}

	@Test
	void avatarIsStoredAndServedBack() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		assertThat(status(ana.putFile("/v1/me/avatar", "foto.jpg", "image/jpeg", JPEG))).isEqualTo(204);

		MvcResult served = ana.get("/v1/me/avatar");
		assertThat(status(served)).isEqualTo(200);
		assertThat(served.getResponse().getContentType()).isEqualTo("image/jpeg");
		assertThat(served.getResponse().getContentAsByteArray()).isEqualTo(JPEG);
		assertThat(meField(ana, "$.avatarUpdatedAt")).isNotNull();
	}

	@Test
	void pngAvatarIsDetectedByContentNotByFileName() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		assertThat(status(ana.putFile("/v1/me/avatar", "foto.jpg", "image/jpeg", PNG))).isEqualTo(204);

		assertThat(ana.get("/v1/me/avatar").getResponse().getContentType()).isEqualTo("image/png");
	}

	@Test
	void nonImageAvatarIsRejected() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.putFile("/v1/me/avatar", "foto.jpg", "image/jpeg", TEXT);

		assertThat(status(result)).isEqualTo(400);
		assertThat(code(result)).isEqualTo("AVATAR_INVALID");
		assertThat(status(ana.get("/v1/me/avatar"))).isEqualTo(404);
	}

	@Test
	void avatarOverTwoMegabytesIsTooLarge() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		byte[] big = new byte[2 * 1024 * 1024 + 1];
		System.arraycopy(JPEG, 0, big, 0, JPEG.length);

		MvcResult result = ana.putFile("/v1/me/avatar", "grande.jpg", "image/jpeg", big);

		assertThat(status(result)).isEqualTo(413);
		assertThat(code(result)).isEqualTo("AVATAR_TOO_LARGE");
	}

	@Test
	void avatarCanBeRemoved() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ana.putFile("/v1/me/avatar", "foto.jpg", "image/jpeg", JPEG);

		assertThat(status(ana.delete("/v1/me/avatar"))).isEqualTo(204);

		assertThat(status(ana.get("/v1/me/avatar"))).isEqualTo(404);
		assertThat(meField(ana, "$.avatarUpdatedAt")).isNull();
	}

	@Test
	void profileChangesRequireASession() throws Exception {
		MvcResult result = newClient().put("/v1/me/background", "{\"backgroundKey\":\"CASA\"}");

		assertThat(status(result)).isEqualTo(401);
	}
}
