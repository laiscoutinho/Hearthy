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

	private String createGroup(ApiClient client, String name) throws Exception {
		MvcResult result = client.post("/v1/groups", body(name, "FRIENDS"));
		assertThat(status(result)).isEqualTo(201);
		return text(result, "$.id");
	}

	private String inviteToken(ApiClient admin, String groupId) throws Exception {
		MvcResult result = admin.post("/v1/groups/" + groupId + "/invites", "{}");
		assertThat(status(result)).isEqualTo(201);
		return text(result, "$.token");
	}

	private MvcResult requestJoin(ApiClient client, String token) throws Exception {
		return client.post("/v1/invites/" + token + "/requests", "{}");
	}

	private String pendingRequestId(ApiClient admin, String groupId) throws Exception {
		return text(admin.get("/v1/groups/" + groupId + "/join-requests"), "$.data[0].id");
	}

	private MvcResult approve(ApiClient admin, String groupId) throws Exception {
		return admin.post("/v1/groups/" + groupId + "/join-requests/" + pendingRequestId(admin, groupId) + "/approve", "{}");
	}

	/** Pessoa entra no grupo pelo convite e o administrador aprova. */
	private void addMember(ApiClient admin, String groupId, ApiClient newcomer) throws Exception {
		requestJoin(newcomer, inviteToken(admin, groupId));
		assertThat(status(approve(admin, groupId))).isEqualTo(200);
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
	void inviteFlowEndsWithApprovedMember() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		String token = inviteToken(ana, id);

		MvcResult preview = bruno.get("/v1/invites/" + token);
		assertThat(status(preview)).isEqualTo(200);
		assertThat(field(preview, "$.groupName")).isEqualTo("Turma");
		assertThat(field(preview, "$.memberCount")).isEqualTo(1);

		MvcResult request = requestJoin(bruno, token);
		assertThat(status(request)).isEqualTo(202);

		MvcResult approval = approve(ana, id);
		assertThat(status(approval)).isEqualTo(200);
		assertThat(field(approval, "$.role")).isEqualTo("MEMBER");
		assertThat(field(bruno.get("/v1/groups/" + id), "$.myRole")).isEqualTo("MEMBER");
		assertThat(field(ana.get("/v1/groups/" + id + "/members"), "$.data.length()")).isEqualTo(2);
	}

	@Test
	void duplicatePendingRequestIsRejected() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		String token = inviteToken(ana, id);
		requestJoin(bruno, token);

		MvcResult again = requestJoin(bruno, token);

		assertThat(status(again)).isEqualTo(409);
		assertThat(code(again)).isEqualTo("JOIN_REQUEST_PENDING");
	}

	@Test
	void declinedPersonCanRequestAgain() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		String token = inviteToken(ana, id);
		requestJoin(bruno, token);
		String requestId = pendingRequestId(ana, id);
		assertThat(status(ana.post("/v1/groups/" + id + "/join-requests/" + requestId + "/decline", "{}")))
				.isEqualTo(204);

		assertThat(status(requestJoin(bruno, token))).isEqualTo(202);
	}

	@Test
	void approvingTwiceIsRejected() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		requestJoin(bruno, inviteToken(ana, id));
		String requestId = pendingRequestId(ana, id);
		ana.post("/v1/groups/" + id + "/join-requests/" + requestId + "/approve", "{}");

		MvcResult again = ana.post("/v1/groups/" + id + "/join-requests/" + requestId + "/approve", "{}");

		assertThat(status(again)).isEqualTo(409);
		assertThat(code(again)).isEqualTo("REQUEST_NOT_PENDING");
	}

	@Test
	void memberCannotApproveOrInviteByDefault() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		addMember(ana, id, bruno);

		MvcResult invite = bruno.post("/v1/groups/" + id + "/invites", "{}");
		MvcResult list = bruno.get("/v1/groups/" + id + "/join-requests");

		assertThat(status(invite)).isEqualTo(403);
		assertThat(code(invite)).isEqualTo("NOT_GROUP_ADMIN");
		assertThat(status(list)).isEqualTo(403);
	}

	@Test
	void membersCanInviteWhenSettingAllows() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		addMember(ana, id, bruno);
		assertThat(status(ana.patch("/v1/groups/" + id + "/settings",
				"{\"membersCanInvite\":true,\"inviteLinkTtlHours\":24}"))).isEqualTo(200);

		MvcResult invite = bruno.post("/v1/groups/" + id + "/invites", "{}");

		assertThat(status(invite)).isEqualTo(201);
		assertThat(field(invite, "$.expiresAt")).isNotNull();
	}

	@Test
	void revokedInviteIsGone() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		MvcResult invite = ana.post("/v1/groups/" + id + "/invites", "{}");
		String token = text(invite, "$.token");
		assertThat(status(ana.delete("/v1/groups/" + id + "/invites/" + field(invite, "$.id")))).isEqualTo(204);

		MvcResult preview = bruno.get("/v1/invites/" + token);
		MvcResult request = requestJoin(bruno, token);

		assertThat(status(preview)).isEqualTo(410);
		assertThat(code(preview)).isEqualTo("INVITE_EXPIRED");
		assertThat(status(request)).isEqualTo(410);
	}

	@Test
	void unknownTokenIsNotFound() throws Exception {
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");

		MvcResult result = bruno.get("/v1/invites/" + "a".repeat(43));

		assertThat(status(result)).isEqualTo(404);
		assertThat(code(result)).isEqualTo("INVITE_NOT_FOUND");
	}

	@Test
	void memberCannotRequestToJoinAgain() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String id = createGroup(ana, "Turma");

		MvcResult result = requestJoin(ana, inviteToken(ana, id));

		assertThat(status(result)).isEqualTo(409);
		assertThat(code(result)).isEqualTo("ALREADY_MEMBER");
	}

	@Test
	void creatorLeavesOnlyAfterAnotherAdminExists() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		addMember(ana, id, bruno);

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
		addMember(ana, id, bruno);
		addMember(ana, id, carla);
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
	void adminRemovesMemberButCannotRemoveSelf() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		ApiClient bruno = verifiedClient("bruno@example.com", "Bruno");
		String id = createGroup(ana, "Turma");
		addMember(ana, id, bruno);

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
		addMember(ana, id, bruno);

		assertThat(status(bruno.delete("/v1/groups/" + id))).isEqualTo(403);

		assertThat(status(ana.delete("/v1/groups/" + id))).isEqualTo(202);
		assertThat(status(bruno.get("/v1/groups/" + id))).isEqualTo(404);
	}

	@Test
	void approvalRespectsRequesterPlanLimit() throws Exception {
		// Rosa cria 2 grupos e entra em 3 de outras pessoas: 5 vínculos, o limite do plano Grátis.
		ApiClient rosa = verifiedClient("rosa@example.com", "Rosa");
		createGroup(rosa, "Dela 1");
		createGroup(rosa, "Dela 2");
		for (int i = 0; i < 3; i++) {
			ApiClient owner = verifiedClient("dono" + i + "@example.com", "Dono " + i);
			addMember(owner, createGroup(owner, "Grupo " + i), rosa);
		}
		assertThat(field(rosa.get("/v1/groups"), "$.data.length()")).isEqualTo(5);

		ApiClient ana = verifiedClient("ana@example.com", "Ana");
		String target = createGroup(ana, "Alvo");
		requestJoin(rosa, inviteToken(ana, target));
		MvcResult approve = approve(ana, target);

		assertThat(status(approve)).isEqualTo(409);
		assertThat(code(approve)).isEqualTo("GROUP_LIMIT_REACHED");
	}

	@Test
	void malformedGroupBodyIsValidationError() throws Exception {
		ApiClient ana = verifiedClient("ana@example.com", "Ana");

		MvcResult result = ana.post("/v1/groups", "{\"name\":\"\",\"kind\":\"FRIENDS\"}");

		assertThat(status(result)).isEqualTo(400);
		assertThat(code(result)).isEqualTo("VALIDATION_FAILED");
	}
}
