package com.hearthy.groups.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.support.ApiClient;
import com.hearthy.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

class GroupsIntegrationTest extends IntegrationTest {

	private static Object field(MvcResult result, String path) throws Exception {
		return JsonPath.read(result.getResponse().getContentAsString(), path);
	}

	private static String text(MvcResult result, String path) throws Exception {
		return JsonPath.read(result.getResponse().getContentAsString(), path);
	}

	private static int status(MvcResult result) {
		return result.getResponse().getStatus();
	}

	private static String code(MvcResult result) throws Exception {
		return text(result, "$.code");
	}

	private static String body(String name, String kind) {
		return "{\"name\":\"" + name + "\",\"kind\":\"" + kind + "\"}";
	}

	private static String idJson(String userId) {
		return "{\"userId\":\"" + userId + "\"}";
	}

	private static String emailsJson(String... emails) {
		StringBuilder json = new StringBuilder("{\"emails\":[");
		for (int i = 0; i < emails.length; i++) {
			json.append(i == 0 ? "" : ",").append("\"").append(emails[i]).append("\"");
		}
		return json.append("]}").toString();
	}

	private String createGroup(ApiClient client, String name) throws Exception {
		MvcResult result = client.post("/v1/groups", body(name, "FRIENDS"));
		assertThat(status(result)).isEqualTo(201);
		return text(result, "$.id");
	}

	private String createPublicGroup(ApiClient client, String name) throws Exception {
		MvcResult result = client.post("/v1/groups",
				"{\"name\":\"" + name + "\",\"kind\":\"FRIENDS\",\"visibility\":\"PUBLIC\"}");
		assertThat(status(result)).isEqualTo(201);
		return text(result, "$.id");
	}

	private String linkToken(ApiClient admin, String groupId) throws Exception {
		MvcResult result = admin.post("/v1/groups/" + groupId + "/invites", "{}");
		assertThat(status(result)).isEqualTo(201);
		return text(result, "$.token");
	}

	/** Convida por e-mail e devolve o token do convite criado para esse e-mail. */
	private String emailToken(ApiClient admin, String groupId, String email) throws Exception {
		MvcResult result = admin.post("/v1/groups/" + groupId + "/email-invites", emailsJson(email));
		assertThat(status(result)).isEqualTo(201);
		return text(result, "$.data[0].invite.token");
	}

	private MvcResult join(ApiClient client, String token) throws Exception {
		return client.post("/v1/invites/" + token + "/join", "{}");
	}

	/** Grupo fechado: convida por e-mail e a pessoa entra com a própria conta. */
	private void addMember(ApiClient admin, String groupId, ApiClient newcomer, String email) throws Exception {
		assertThat(status(join(newcomer, emailToken(admin, groupId, email)))).isEqualTo(200);
	}

	@Test
	void creatorBecomesAdminAndSeesGroup() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createGroup(ana, "Casa");

		MvcResult group = ana.get("/v1/groups/" + id);

		assertThat(status(group)).isEqualTo(200);
		assertThat(field(group, "$.myRole")).isEqualTo("ADMIN");
		assertThat(field(group, "$.memberCount")).isEqualTo(1);
		assertThat(field(group, "$.kind")).isEqualTo("FRIENDS");
		assertThat(field(group, "$.visibility")).isEqualTo("CLOSED");
		assertThat(field(group, "$.status")).isEqualTo("WAITING_MEMBERS");
		assertThat(field(group, "$.maxMembers")).isEqualTo(50);
		assertThat(field(group, "$.seatsTaken")).isEqualTo(1);
	}

	@Test
	void groupCanBeCreatedAsPublic() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.post("/v1/groups",
				"{\"name\":\"Aberta\",\"kind\":\"FRIENDS\",\"visibility\":\"PUBLIC\"}");

		assertThat(status(result)).isEqualTo(201);
		assertThat(field(result, "$.visibility")).isEqualTo("PUBLIC");
	}

	@Test
	void unknownVisibilityIsValidationError() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.post("/v1/groups",
				"{\"name\":\"Casa\",\"kind\":\"FRIENDS\",\"visibility\":\"SECRETO\"}");

		assertThat(status(result)).isEqualTo(400);
		assertThat(code(result)).isEqualTo("VALIDATION_FAILED");
	}

	@Test
	void anonymousRequestsAreRejected() throws Exception {
		MvcResult result = newClient().post("/v1/groups", body("Casa", "FRIENDS"));

		assertThat(status(result)).isEqualTo(401);
		assertThat(code(result)).isEqualTo("UNAUTHENTICATED");
	}

	@Test
	void freePlanAllowsTwoCreatedGroupsThenBlocks() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		createGroup(ana, "Um");
		createGroup(ana, "Dois");

		MvcResult third = ana.post("/v1/groups", body("Tres", "FRIENDS"));

		assertThat(status(third)).isEqualTo(409);
		assertThat(code(third)).isEqualTo("GROUP_LIMIT_REACHED");
	}

	@Test
	void nonMembersDoNotSeeTheGroup() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Privado");

		MvcResult result = bruno.get("/v1/groups/" + id);

		assertThat(status(result)).isEqualTo(404);
		assertThat(code(result)).isEqualTo("GROUP_NOT_FOUND");
	}

	@Test
	void listPaginatesWithOpaqueCursor() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		createGroup(ana, "Primeiro");
		createGroup(ana, "Segundo");

		MvcResult first = ana.get("/v1/groups?limit=1");
		String firstName = text(first, "$.data[0].name");
		String cursor = text(first, "$.nextCursor");
		MvcResult second = ana.get("/v1/groups?limit=1&cursor=" + cursor);

		assertThat(field(second, "$.data.length()")).isEqualTo(1);
		assertThat(field(second, "$.data[0].name")).isNotEqualTo(firstName);
	}

	@Test
	void invalidCursorIsBadRequest() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.get("/v1/groups?cursor=lixo");

		assertThat(status(result)).isEqualTo(400);
		assertThat(code(result)).isEqualTo("VALIDATION_FAILED");
	}

	@Test
	void emailInviteIsAcceptedByTheInvitedAccountAndNormalizesAddress() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");

		MvcResult invite = ana.post("/v1/groups/" + id + "/email-invites", emailsJson("  Bruno@Example.COM "));
		assertThat(status(invite)).isEqualTo(201);
		assertThat(field(invite, "$.data[0].email")).isEqualTo("bruno@example.com");
		assertThat(field(invite, "$.data[0].status")).isEqualTo("INVITED");

		MvcResult joined = join(bruno, text(invite, "$.data[0].invite.token"));

		assertThat(status(joined)).isEqualTo(200);
		assertThat(field(joined, "$.myRole")).isEqualTo("MEMBER");
		assertThat(field(joined, "$.status")).isEqualTo("ACTIVE");
		assertThat(field(ana.get("/v1/groups/" + id), "$.memberCount")).isEqualTo(2);
	}

	@Test
	void emailInviteCannotBeAcceptedByAnotherAccount() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		String token = emailToken(ana, id, "carla@example.com");

		MvcResult result = join(bruno, token);

		assertThat(status(result)).isEqualTo(403);
		assertThat(code(result)).isEqualTo("INVITE_OTHER_EMAIL");
	}

	@Test
	void emailInviteIsSingleUse() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		String token = emailToken(ana, id, "bruno@example.com");
		assertThat(status(join(bruno, token))).isEqualTo(200);
		assertThat(status(bruno.post("/v1/groups/" + id + "/leave", "{}"))).isEqualTo(204);

		MvcResult again = join(bruno, token);

		assertThat(status(again)).isEqualTo(410);
		assertThat(code(again)).isEqualTo("INVITE_EXPIRED");
	}

	@Test
	void closedGroupHasNoInviteLink() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createGroup(ana, "Fechada");

		MvcResult result = ana.post("/v1/groups/" + id + "/invites", "{}");

		assertThat(status(result)).isEqualTo(409);
		assertThat(code(result)).isEqualTo("GROUP_NOT_PUBLIC");
	}

	@Test
	void publicLinkJoinsDirectlyWithoutApproval() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createPublicGroup(ana, "Aberta");

		MvcResult joined = join(bruno, linkToken(ana, id));

		assertThat(status(joined)).isEqualTo(200);
		assertThat(field(joined, "$.myRole")).isEqualTo("MEMBER");
		assertThat(field(bruno.get("/v1/groups/" + id), "$.myRole")).isEqualTo("MEMBER");
	}

	@Test
	void publicLinkStaysValidForOthersUntilRevoked() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		ApiClient carla = verifiedClient("carla@example.com", "Carla");
		String id = createPublicGroup(ana, "Aberta");
		MvcResult invite = ana.post("/v1/groups/" + id + "/invites", "{}");
		String token = text(invite, "$.token");

		assertThat(status(join(bruno, token))).isEqualTo(200);
		assertThat(status(join(carla, token))).isEqualTo(200);
		assertThat(status(ana.delete("/v1/groups/" + id + "/invites/" + field(invite, "$.id")))).isEqualTo(204);
		assertThat(status(join(verifiedClient("dani@example.com", "Dani"), token))).isEqualTo(410);
	}

	@Test
	void linkStopsWorkingWhenGroupBecomesClosed() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createPublicGroup(ana, "Aberta");
		String token = linkToken(ana, id);
		assertThat(status(ana.patch("/v1/groups/" + id, "{\"name\":\"Aberta\",\"visibility\":\"CLOSED\"}")))
				.isEqualTo(200);

		MvcResult result = join(bruno, token);

		assertThat(status(result)).isEqualTo(410);
		assertThat(code(result)).isEqualTo("INVITE_EXPIRED");
	}

	@Test
	void invalidEmailsAreReportedWithoutFailingTheBatch() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createGroup(ana, "Turma");

		MvcResult result = ana.post("/v1/groups/" + id + "/email-invites",
				emailsJson("nao-e-email", "bruno@example.com"));

		assertThat(status(result)).isEqualTo(201);
		assertThat(field(result, "$.data[0].status")).isEqualTo("INVALID");
		assertThat(field(result, "$.data[1].status")).isEqualTo("INVITED");
	}

	@Test
	void repeatedOpenEmailInviteIsReportedAsAlreadyInvited() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createGroup(ana, "Turma");
		emailToken(ana, id, "bruno@example.com");

		MvcResult again = ana.post("/v1/groups/" + id + "/email-invites", emailsJson("bruno@example.com"));

		assertThat(status(again)).isEqualTo(201);
		assertThat(field(again, "$.data[0].status")).isEqualTo("ALREADY_INVITED");
	}

	@Test
	void memberCannotInviteByEmailOrLinkByDefault() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createPublicGroup(ana, "Turma");
		addMember(ana, id, bruno, "bruno@example.com");

		MvcResult byEmail = bruno.post("/v1/groups/" + id + "/email-invites", emailsJson("carla@example.com"));
		MvcResult byLink = bruno.post("/v1/groups/" + id + "/invites", "{}");
		MvcResult list = bruno.get("/v1/groups/" + id + "/invites");

		assertThat(status(byEmail)).isEqualTo(403);
		assertThat(code(byEmail)).isEqualTo("NOT_GROUP_ADMIN");
		assertThat(status(byLink)).isEqualTo(403);
		assertThat(status(list)).isEqualTo(403);
	}

	@Test
	void membersCanInviteWhenSettingAllows() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		addMember(ana, id, bruno, "bruno@example.com");
		assertThat(status(ana.patch("/v1/groups/" + id + "/settings",
				"{\"membersCanInvite\":true,\"inviteLinkTtlHours\":24}"))).isEqualTo(200);

		MvcResult invite = bruno.post("/v1/groups/" + id + "/email-invites", emailsJson("carla@example.com"));

		assertThat(status(invite)).isEqualTo(201);
		assertThat(field(invite, "$.data[0].status")).isEqualTo("INVITED");
	}

	@Test
	void groupIsFullAtFiftySeatsCountingOpenEmailInvites() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createGroup(ana, "Cheia");
		String[] first = new String[49];
		for (int i = 0; i < first.length; i++) {
			first[i] = "pessoa" + i + "@example.com";
		}
		assertThat(status(ana.post("/v1/groups/" + id + "/email-invites", emailsJson(first)))).isEqualTo(201);
		assertThat(field(ana.get("/v1/groups/" + id), "$.seatsTaken")).isEqualTo(50);

		MvcResult extra = ana.post("/v1/groups/" + id + "/email-invites", emailsJson("mais@example.com"));

		assertThat(status(extra)).isEqualTo(409);
		assertThat(code(extra)).isEqualTo("GROUP_FULL");
	}

	@Test
	void linkJoinIsBlockedWhenGroupIsFull() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createPublicGroup(ana, "Cheia");
		String[] invites = new String[49];
		for (int i = 0; i < invites.length; i++) {
			invites[i] = "pessoa" + i + "@example.com";
		}
		ana.post("/v1/groups/" + id + "/email-invites", emailsJson(invites));
		String token = linkToken(ana, id);

		MvcResult result = join(verifiedClient("bruno@example.com", "Bruno"), token);

		assertThat(status(result)).isEqualTo(409);
		assertThat(code(result)).isEqualTo("GROUP_FULL");
	}

	@Test
	void revokedInviteIsGone() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createPublicGroup(ana, "Turma");
		MvcResult invite = ana.post("/v1/groups/" + id + "/invites", "{}");
		String token = text(invite, "$.token");
		assertThat(status(ana.delete("/v1/groups/" + id + "/invites/" + field(invite, "$.id")))).isEqualTo(204);

		MvcResult preview = bruno.get("/v1/invites/" + token);
		MvcResult joined = join(bruno, token);

		assertThat(status(preview)).isEqualTo(410);
		assertThat(code(preview)).isEqualTo("INVITE_EXPIRED");
		assertThat(status(joined)).isEqualTo(410);
	}

	@Test
	void unknownTokenIsNotFound() throws Exception {
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");

		MvcResult result = bruno.get("/v1/invites/" + "a".repeat(43));

		assertThat(status(result)).isEqualTo(404);
		assertThat(code(result)).isEqualTo("INVITE_NOT_FOUND");
	}

	@Test
	void memberCannotJoinAgain() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createPublicGroup(ana, "Turma");

		MvcResult result = join(ana, linkToken(ana, id));

		assertThat(status(result)).isEqualTo(409);
		assertThat(code(result)).isEqualTo("ALREADY_MEMBER");
	}

	@Test
	void creatorLeavesOnlyAfterAnotherAdminExists() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		addMember(ana, id, bruno, "bruno@example.com");

		MvcResult blocked = ana.post("/v1/groups/" + id + "/leave", "{}");
		assertThat(status(blocked)).isEqualTo(409);
		assertThat(code(blocked)).isEqualTo("CREATOR_MUST_TRANSFER_ADMIN");

		assertThat(status(ana.put("/v1/groups/" + id + "/admin", idJson(userId("bruno@example.com")))))
				.isEqualTo(204);
		assertThat(status(ana.post("/v1/groups/" + id + "/leave", "{}"))).isEqualTo(204);
		assertThat(field(bruno.get("/v1/groups/" + id), "$.myRole")).isEqualTo("ADMIN");
	}

	@Test
	void soleNonCreatorAdminLeavingPromotesOldestMember() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		ApiClient carla = verifiedClient("carla@example.com", "Carla");
		String id = createGroup(ana, "Turma");
		addMember(ana, id, bruno, "bruno@example.com");
		addMember(ana, id, carla, "carla@example.com");
		ana.put("/v1/groups/" + id + "/admin", idJson(userId("bruno@example.com")));
		assertThat(status(ana.post("/v1/groups/" + id + "/leave", "{}"))).isEqualTo(204);

		assertThat(status(bruno.post("/v1/groups/" + id + "/leave", "{}"))).isEqualTo(204);

		assertThat(field(carla.get("/v1/groups/" + id), "$.myRole")).isEqualTo("ADMIN");
	}

	@Test
	void lastMemberLeavingEndsTheGroup() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createGroup(ana, "Sozinha");

		assertThat(status(ana.post("/v1/groups/" + id + "/leave", "{}"))).isEqualTo(204);

		assertThat(status(ana.get("/v1/groups/" + id))).isEqualTo(404);
		assertThat(field(ana.get("/v1/groups"), "$.data.length()")).isEqualTo(0);
	}

	@Test
	void groupWithOnlyTheAdminIsWaitingForMembers() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");

		assertThat(field(ana.get("/v1/groups/" + id), "$.status")).isEqualTo("WAITING_MEMBERS");

		addMember(ana, id, bruno, "bruno@example.com");
		assertThat(field(ana.get("/v1/groups/" + id), "$.status")).isEqualTo("ACTIVE");
	}

	@Test
	void adminRemovesMemberButCannotRemoveSelf() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		addMember(ana, id, bruno, "bruno@example.com");

		MvcResult self = ana.delete("/v1/groups/" + id + "/members/" + userId("ana@example.com"));
		assertThat(status(self)).isEqualTo(409);
		assertThat(code(self)).isEqualTo("USE_LEAVE_TO_EXIT");

		assertThat(status(ana.delete("/v1/groups/" + id + "/members/" + userId("bruno@example.com"))))
				.isEqualTo(204);
		assertThat(status(bruno.get("/v1/groups/" + id))).isEqualTo(404);
	}

	@Test
	void onlyAdminDeletesGroupAndItDisappears() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		addMember(ana, id, bruno, "bruno@example.com");

		assertThat(status(bruno.delete("/v1/groups/" + id))).isEqualTo(403);

		assertThat(status(ana.delete("/v1/groups/" + id))).isEqualTo(202);
		assertThat(status(bruno.get("/v1/groups/" + id))).isEqualTo(404);
	}

	@Test
	void joinRespectsRequesterPlanLimit() throws Exception {
		// Rosa cria 2 grupos e entra em 3 de outras pessoas: 5 vínculos, o limite do plano Grátis.
		ApiClient rosa = verifiedClient("rosa@example.com", "Rosa");
		createGroup(rosa, "Dela 1");
		createGroup(rosa, "Dela 2");
		for (int i = 0; i < 3; i++) {
			ApiClient owner = verifiedClient("dono" + i + "@example.com", "Dono " + i);
			addMember(owner, createGroup(owner, "Grupo " + i), rosa, "rosa@example.com");
		}
		assertThat(field(rosa.get("/v1/groups"), "$.data.length()")).isEqualTo(5);

		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String target = createGroup(ana, "Alvo");
		MvcResult result = join(rosa, emailToken(ana, target, "rosa@example.com"));

		assertThat(status(result)).isEqualTo(409);
		assertThat(code(result)).isEqualTo("GROUP_LIMIT_REACHED");
	}

	@Test
	void malformedGroupBodyIsValidationError() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.post("/v1/groups", "{\"name\":\"\",\"kind\":\"FRIENDS\"}");

		assertThat(status(result)).isEqualTo(400);
		assertThat(code(result)).isEqualTo("VALIDATION_FAILED");
	}
}
