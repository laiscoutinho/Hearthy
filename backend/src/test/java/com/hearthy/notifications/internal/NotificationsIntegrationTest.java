package com.hearthy.notifications.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.web.servlet.MvcResult;

class NotificationsIntegrationTest extends IntegrationTest {

	private static Object field(MvcResult result, String path) throws Exception {
		return JsonPath.read(result.getResponse().getContentAsString(), path);
	}

	private static String text(MvcResult result, String path) throws Exception {
		return JsonPath.read(result.getResponse().getContentAsString(), path);
	}

	private static int status(MvcResult result) {
		return result.getResponse().getStatus();
	}

	private static String createGroup(ApiClient client, String name) throws Exception {
		MvcResult result = client.post("/v1/groups", "{\"name\":\"" + name + "\",\"kind\":\"FRIENDS\"}");
		return text(result, "$.id");
	}

	/** Convida por e-mail e devolve o token do convite enviado a esse endereço. */
	private static String emailInviteToken(ApiClient admin, String groupId, String email) throws Exception {
		MvcResult result = admin.post("/v1/groups/" + groupId + "/email-invites",
				"{\"emails\":[\"" + email + "\"]}");
		return text(result, "$.data[0].invite.token");
	}

	/** Grava uma notificação na caixa de entrada, como os fluxos de domínio farão. */
	private void givenNotification(String email, String type, String title) {
		jdbc.sql("""
				INSERT INTO notifications (id, user_id, type, title, body, created_at)
				VALUES (:id, :userId, :type, :title, 'Corpo da notificação', :now)
				""")
				.param("id", UUID.randomUUID())
				.param("userId", UUID.fromString(userId(email)))
				.param("type", type)
				.param("title", title)
				.param("now", java.sql.Timestamp.from(Instant.now()))
				.update();
	}

	private static String firstNotificationId(ApiClient client) throws Exception {
		return text(client.get("/v1/notifications"), "$.data[0].id");
	}

	@Test
	void emailInviteDoesNotCreateInboxEntryAndSendsMail() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");

		String token = emailInviteToken(ana, id, "bruno@example.com");

		assertThat(token).isNotBlank();
		assertThat(field(bruno.get("/v1/notifications"), "$.data.length()")).isEqualTo(0);
		SimpleMailMessage mail = lastMail();
		assertThat(mail.getSubject()).isEqualTo("Hearthy: Convite para o grupo Turma");
		assertThat(mail.getTo()).containsExactly("bruno@example.com");
	}

	@Test
	void mailFailureDoesNotBreakEmailInvite() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		doThrow(new RuntimeException("smtp fora")).when(mailSender).send(any(SimpleMailMessage.class));
		String id = createGroup(ana, "Turma");

		MvcResult result = ana.post("/v1/groups/" + id + "/email-invites",
				"{\"emails\":[\"bruno@example.com\"]}");

		assertThat(status(result)).isEqualTo(201);
		assertThat(field(result, "$.data[0].status")).isEqualTo("INVITED");
	}

	@Test
	void markReadAndReadAll() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		givenNotification("ana@example.com", "GROUP_INVITE", "Primeira");
		givenNotification("ana@example.com", "GROUP_INVITE", "Segunda");

		assertThat(status(ana.post("/v1/notifications/" + firstNotificationId(ana) + "/read", "{}")))
				.isEqualTo(204);
		assertThat(field(ana.get("/v1/notifications?unread=true"), "$.data.length()")).isEqualTo(1);

		assertThat(status(ana.post("/v1/notifications/read-all", "{}"))).isEqualTo(204);
		assertThat(field(ana.get("/v1/notifications?unread=true"), "$.data.length()")).isEqualTo(0);
	}

	@Test
	void anotherUsersNotificationIsNotFound() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		givenNotification("bruno@example.com", "GROUP_INVITE", "Só do Bruno");
		String brunoNotification = firstNotificationId(bruno);

		MvcResult result = ana.post("/v1/notifications/" + brunoNotification + "/read", "{}");

		assertThat(status(result)).isEqualTo(404);
		assertThat(field(result, "$.code")).isEqualTo("NOTIFICATION_NOT_FOUND");
	}

	@Test
	void defaultPreferencesAreInAppOnAndEmailOff() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.get("/v1/me/notification-preferences");

		assertThat(status(result)).isEqualTo(200);
		assertThat(field(result, "$.JOIN_REQUEST.IN_APP")).isEqualTo(true);
		assertThat(field(result, "$.JOIN_REQUEST.EMAIL")).isEqualTo(false);
		assertThat(field(result, "$.DELETION_WARNING.EMAIL")).isEqualTo(true);
	}

	@Test
	void disabledInAppChannelIsStoredAndReturned() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.put("/v1/me/notification-preferences",
				"{\"GROUP_INVITE\":{\"IN_APP\":false,\"EMAIL\":true}}");

		assertThat(status(result)).isEqualTo(200);
		assertThat(field(result, "$.GROUP_INVITE.IN_APP")).isEqualTo(false);
		assertThat(field(result, "$.GROUP_INVITE.EMAIL")).isEqualTo(true);
	}

	@Test
	void mandatoryNoticesCannotBeSwitchedOff() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.put("/v1/me/notification-preferences",
				"{\"DELETION_WARNING\":{\"IN_APP\":true,\"EMAIL\":false}}");

		assertThat(status(result)).isEqualTo(422);
		assertThat(field(result, "$.code")).isEqualTo("PREFERENCE_NOT_CHANGEABLE");
	}

	@Test
	void unknownTypeOrChannelIsBadRequest() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult unknownType = ana.put("/v1/me/notification-preferences",
				"{\"NAO_EXISTE\":{\"IN_APP\":true}}");
		MvcResult unknownChannel = ana.put("/v1/me/notification-preferences",
				"{\"JOIN_REQUEST\":{\"PUSH\":true}}");

		assertThat(status(unknownType)).isEqualTo(400);
		assertThat(field(unknownType, "$.code")).isEqualTo("VALIDATION_FAILED");
		assertThat(status(unknownChannel)).isEqualTo(400);
	}

	@Test
	void putReplacesPreviousChoices() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ana.put("/v1/me/notification-preferences", "{\"JOIN_REQUEST\":{\"IN_APP\":false,\"EMAIL\":true}}");

		MvcResult result = ana.put("/v1/me/notification-preferences", "{}");

		assertThat(status(result)).isEqualTo(200);
		assertThat(field(result, "$.JOIN_REQUEST.IN_APP")).isEqualTo(true);
		assertThat(field(result, "$.JOIN_REQUEST.EMAIL")).isEqualTo(false);
	}

	@Test
	void anonymousPreferencesAreRejected() throws Exception {
		MvcResult result = newClient().get("/v1/me/notification-preferences");

		assertThat(status(result)).isEqualTo(401);
	}
}
