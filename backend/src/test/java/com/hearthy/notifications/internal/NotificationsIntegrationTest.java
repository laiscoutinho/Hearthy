package com.hearthy.notifications.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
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

	private static String inviteToken(ApiClient admin, String groupId) throws Exception {
		return text(admin.post("/v1/groups/" + groupId + "/invites", "{}"), "$.token");
	}

	private static String pendingRequestId(ApiClient admin, String groupId) throws Exception {
		return text(admin.get("/v1/groups/" + groupId + "/join-requests"), "$.data[0].id");
	}

	/** Pedido de entrada: o newcomer pede pelo convite e o admin aprova. */
	private static void join(ApiClient admin, String groupId, ApiClient newcomer) throws Exception {
		newcomer.post("/v1/invites/" + inviteToken(admin, groupId) + "/requests", "{}");
		admin.post("/v1/groups/" + groupId + "/join-requests/" + pendingRequestId(admin, groupId) + "/approve", "{}");
	}

	private static String firstNotificationId(ApiClient client) throws Exception {
		return text(client.get("/v1/notifications"), "$.data[0].id");
	}

	@Test
	void adminGetsJoinRequestButMembersDoNot() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		ApiClient carla = verifiedClient("carla@example.com", "Carla");
		String id = createGroup(ana, "Turma");
		join(ana, id, bruno);
		bruno.post("/v1/invites/" + inviteToken(ana, id) + "/requests", "{}");

		MvcResult adminInbox = ana.get("/v1/notifications");
		MvcResult memberInbox = bruno.get("/v1/notifications");

		assertThat(field(adminInbox, "$.data[0].type")).isEqualTo("JOIN_REQUEST");
		assertThat(field(adminInbox, "$.data[0].groupId")).isEqualTo(id);
		assertThat(field(adminInbox, "$.data[0].read")).isEqualTo(false);
		assertThat(field(memberInbox, "$.data.length()")).isEqualTo(1);
		assertThat(field(memberInbox, "$.data[0].type")).isEqualTo("JOIN_APPROVED");
		assertThat(carla.get("/v1/notifications").getResponse().getContentAsString()).contains("\"data\":[]");
	}

	@Test
	void requesterIsNotifiedWhenApproved() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");

		join(ana, id, bruno);

		MvcResult inbox = bruno.get("/v1/notifications");
		assertThat(field(inbox, "$.data[0].type")).isEqualTo("JOIN_APPROVED");
		assertThat(field(inbox, "$.data[0].title")).isEqualTo("Pedido aprovado");
		assertThat(field(inbox, "$.data[0].body")).isEqualTo("Você agora participa de Turma.");
	}

	@Test
	void markReadAndReadAll() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		join(ana, id, bruno);
		join(ana, createGroup(ana, "Outra"), verifiedClient("carla@example.com", "Carla"));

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
		String id = createGroup(ana, "Turma");
		join(ana, id, bruno);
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
	void disablingInAppStopsTheInboxEntryAcrossGroups() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		ApiClient carla = verifiedClient("carla@example.com", "Carla");
		assertThat(status(ana.put("/v1/me/notification-preferences",
				"{\"JOIN_REQUEST\":{\"IN_APP\":false,\"EMAIL\":false}}"))).isEqualTo(200);

		join(ana, createGroup(ana, "Um"), bruno);
		join(ana, createGroup(ana, "Dois"), carla);

		assertThat(field(ana.get("/v1/notifications"), "$.data.length()")).isEqualTo(0);
	}

	@Test
	void enablingEmailSendsMailToRequester() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		assertThat(status(bruno.put("/v1/me/notification-preferences",
				"{\"JOIN_APPROVED\":{\"IN_APP\":true,\"EMAIL\":true}}"))).isEqualTo(200);

		join(ana, createGroup(ana, "Turma"), bruno);

		SimpleMailMessage mail = lastMail();
		assertThat(mail.getSubject()).isEqualTo("Hearthy: Pedido aprovado");
		assertThat(mail.getTo()).containsExactly("bruno@example.com");
	}

	@Test
	void mailFailureDoesNotBreakApproval() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		bruno.put("/v1/me/notification-preferences", "{\"JOIN_APPROVED\":{\"IN_APP\":true,\"EMAIL\":true}}");
		doThrow(new RuntimeException("smtp fora")).when(mailSender).send(any(SimpleMailMessage.class));
		String id = createGroup(ana, "Turma");

		join(ana, id, bruno);

		assertThat(field(bruno.get("/v1/groups/" + id), "$.myRole")).isEqualTo("MEMBER");
		assertThat(field(bruno.get("/v1/notifications"), "$.data[0].type")).isEqualTo("JOIN_APPROVED");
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
