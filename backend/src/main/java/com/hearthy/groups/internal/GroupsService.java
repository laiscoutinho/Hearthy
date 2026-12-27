package com.hearthy.groups.internal;

import com.hearthy.groups.api.GroupEvents;
import com.hearthy.groups.internal.GroupViews.Group;
import com.hearthy.groups.internal.GroupViews.GroupInput;
import com.hearthy.groups.internal.GroupViews.InvitePreview;
import com.hearthy.groups.internal.GroupViews.JoinRequest;
import com.hearthy.groups.internal.GroupViews.JoinRequestPage;
import com.hearthy.groups.internal.GroupViews.JoinRequestUser;
import com.hearthy.groups.internal.GroupViews.Member;
import com.hearthy.groups.internal.GroupViews.MemberPage;
import com.hearthy.groups.internal.GroupViews.Invite;
import com.hearthy.groups.internal.GroupViews.GroupPage;
import com.hearthy.groups.internal.GroupViews.Settings;
import com.hearthy.groups.internal.GroupViews.SettingsInput;
import com.hearthy.groups.internal.GroupsRepository.GroupRow;
import com.hearthy.groups.internal.GroupsRepository.InviteRow;
import com.hearthy.groups.internal.GroupsRepository.JoinRequestRow;
import com.hearthy.groups.internal.GroupsRepository.MembershipRow;
import com.hearthy.identity.api.AuthenticatedUser;
import com.hearthy.identity.api.UserDirectory;
import com.hearthy.platform.ApiException;
import com.hearthy.platform.Cursor;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras do módulo groups. Quem não participa do grupo recebe 404 GROUP_NOT_FOUND,
 * para não revelar que o grupo existe. Operações de administrador respondem 403 NOT_GROUP_ADMIN.
 */
@Service
@Transactional
public class GroupsService {

	static final String ADMIN = "ADMIN";
	static final String MEMBER = "MEMBER";
	static final int DEFAULT_INVITE_TTL_HOURS = 168;

	private final GroupsRepository groups;
	private final UserDirectory users;
	private final ApplicationEventPublisher events;
	private final Clock clock;
	private final String frontendUrl;

	GroupsService(GroupsRepository groups, UserDirectory users, ApplicationEventPublisher events, Clock clock,
			@Value("${hearthy.web.frontend-url}") String frontendUrl) {
		this.groups = groups;
		this.users = users;
		this.events = events;
		this.clock = clock;
		this.frontendUrl = frontendUrl;
	}

	// ----- grupos -----

	Group create(AuthenticatedUser user, GroupInput input) {
		if (input.kind() == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Campos inválidos: kind");
		}
		groups.lockUser(user.id());
		PlanLimits limits = PlanLimits.forUser(user.id());
		if (groups.countCreatedGroups(user.id()) >= limits.createdGroups()
				|| groups.countMemberships(user.id()) >= limits.totalGroups()) {
			throw new ApiException(HttpStatus.CONFLICT, "GROUP_LIMIT_REACHED",
					"Seu plano atual não permite criar mais grupos.");
		}
		UUID id = UUID.randomUUID();
		Instant now = clock.instant();
		groups.insertGroup(id, input.name().strip(), blankToNull(input.description()), input.kind(), user.id(), now);
		groups.insertMembership(id, user.id(), ADMIN, now);
		return view(find(user, id));
	}

	GroupPage list(AuthenticatedUser user, String cursor, int limit) {
		Cursor after = cursor == null ? null : Cursor.decode(cursor);
		List<GroupRow> rows = groups.listGroups(user.id(),
				after == null ? null : after.at(), after == null ? null : after.id(), limit + 1);
		boolean more = rows.size() > limit;
		List<Group> data = rows.stream().limit(limit).map(GroupsService::view).toList();
		String next = more ? cursorOf(rows.get(limit - 1)) : null;
		return new GroupPage(data, next);
	}

	Group get(AuthenticatedUser user, UUID groupId) {
		return view(find(user, groupId));
	}

	Group update(AuthenticatedUser user, UUID groupId, GroupInput input) {
		var current = find(user, groupId);
		// Descrição ausente mantém a atual; "" (ou espaços) limpa a descrição.
		String description = input.description() == null ? current.description() : blankToNull(input.description());
		groups.updateGroup(groupId, input.name().strip(), description, clock.instant());
		return view(find(user, groupId));
	}

	void delete(AuthenticatedUser user, UUID groupId) {
		requireAdmin(user, groupId);
		groups.softDeleteGroup(groupId, clock.instant());
	}

	/**
	 * Sai do grupo. Último membro: o grupo é encerrado. O criador só sai depois de haver outro administrador.
	 * Se quem sai é o único administrador e não é o criador, o membro mais antigo vira administrador.
	 */
	void leave(AuthenticatedUser user, UUID groupId) {
		GroupRow group = find(user, groupId);
		if (groups.memberCount(groupId) == 1) {
			groups.softDeleteGroup(groupId, clock.instant());
			return;
		}
		if (ADMIN.equals(group.myRole()) && groups.adminCount(groupId) == 1) {
			if (user.id().equals(group.createdBy())) {
				throw new ApiException(HttpStatus.CONFLICT, "CREATOR_MUST_TRANSFER_ADMIN",
						"Antes de sair, indique outro administrador.");
			}
			groups.oldestOtherMember(groupId, user.id()).ifPresent(next -> groups.setRole(groupId, next, ADMIN));
		}
		groups.deleteMembership(groupId, user.id());
	}

	/** Concede administração a um membro. Quem concede continua administrador. */
	void grantAdmin(AuthenticatedUser user, UUID groupId, UUID targetId) {
		requireAdmin(user, groupId);
		String role = groups.roleOf(groupId, targetId)
				.orElseThrow(() -> memberNotFound());
		if (!ADMIN.equals(role)) {
			groups.setRole(groupId, targetId, ADMIN);
		}
	}

	Settings updateSettings(AuthenticatedUser user, UUID groupId, SettingsInput input) {
		requireAdmin(user, groupId);
		groups.updateSettings(groupId, input.membersCanInvite(), input.inviteLinkTtlHours(), clock.instant());
		GroupRow group = find(user, groupId);
		return new Settings(group.membersCanInvite(), group.inviteTtlHours());
	}

	// ----- membros -----

	MemberPage members(AuthenticatedUser user, UUID groupId) {
		find(user, groupId);
		List<MembershipRow> rows = groups.members(groupId);
		Map<UUID, String> names = users.displayNames(rows.stream().map(MembershipRow::userId).toList());
		List<Member> data = rows.stream()
				.map(row -> new Member(row.userId(), names.get(row.userId()), row.role(), row.joinedAt(), null))
				.toList();
		return new MemberPage(data, null);
	}

	void removeMember(AuthenticatedUser user, UUID groupId, UUID targetId) {
		requireAdmin(user, groupId);
		if (user.id().equals(targetId)) {
			throw new ApiException(HttpStatus.CONFLICT, "USE_LEAVE_TO_EXIT",
					"Para sair do grupo, use a opção de sair.");
		}
		if (groups.roleOf(groupId, targetId).isEmpty()) {
			throw memberNotFound();
		}
		groups.deleteMembership(groupId, targetId);
	}

	// ----- convites -----

	Invite createInvite(AuthenticatedUser user, UUID groupId) {
		GroupRow group = find(user, groupId);
		if (!ADMIN.equals(group.myRole()) && !group.membersCanInvite()) {
			throw notAdmin();
		}
		UUID id = UUID.randomUUID();
		Instant now = clock.instant();
		Instant expiresAt = group.inviteTtlHours() == null ? null
				: now.plusSeconds(group.inviteTtlHours() * 3600L);
		String token = InviteTokens.generate();
		groups.insertInvite(id, groupId, token, user.id(), now, expiresAt);
		return new Invite(id, token, inviteUrl(token), now, expiresAt, user.id());
	}

	List<Invite> invites(AuthenticatedUser user, UUID groupId) {
		requireAdmin(user, groupId);
		return groups.activeInvites(groupId).stream().map(this::inviteView).toList();
	}

	void revokeInvite(AuthenticatedUser user, UUID groupId, UUID inviteId) {
		requireAdmin(user, groupId);
		if (!groups.revokeInvite(groupId, inviteId, clock.instant())) {
			throw new ApiException(HttpStatus.NOT_FOUND, "INVITE_NOT_FOUND", "Convite não encontrado.");
		}
	}

	InvitePreview preview(AuthenticatedUser user, String token) {
		InviteRow invite = activeInvite(token);
		return new InvitePreview(invite.groupName(), groups.memberCount(invite.groupId()), invite.kind(),
				invite.expiresAt());
	}

	/** Cria pedido pendente. Recusado pode pedir de novo; pendente ou já membro não. */
	JoinRequest requestJoin(AuthenticatedUser user, String token) {
		InviteRow invite = activeInvite(token);
		if (groups.isMember(invite.groupId(), user.id())) {
			throw new ApiException(HttpStatus.CONFLICT, "ALREADY_MEMBER", "Você já participa deste grupo.");
		}
		UUID requestId = UUID.randomUUID();
		Instant now = clock.instant();
		try {
			groups.insertJoinRequest(requestId, invite.groupId(), user.id(), invite.id(), now);
		} catch (DuplicateKeyException e) {
			throw new ApiException(HttpStatus.CONFLICT, "JOIN_REQUEST_PENDING",
					"Seu pedido já está na fila de aprovação.");
		}
		events.publishEvent(new GroupEvents.JoinRequested(invite.groupId(), invite.groupName(), requestId,
				user.id(), user.displayName(), groups.adminIds(invite.groupId())));
		return new JoinRequest(requestId, "PENDING", now, new JoinRequestUser(user.id(), user.displayName()));
	}

	JoinRequestPage pendingRequests(AuthenticatedUser user, UUID groupId) {
		requireAdmin(user, groupId);
		List<JoinRequestRow> rows = groups.pendingRequests(groupId);
		Map<UUID, String> names = users.displayNames(rows.stream().map(JoinRequestRow::userId).toList());
		List<JoinRequest> data = rows.stream()
				.map(row -> new JoinRequest(row.id(), row.status(), row.createdAt(),
						new JoinRequestUser(row.userId(), names.get(row.userId()))))
				.toList();
		return new JoinRequestPage(data, null);
	}

	/** Aprova o pedido. Confere o limite de grupos do plano de quem pediu, com a linha dele travada. */
	Member approve(AuthenticatedUser admin, UUID groupId, UUID requestId) {
		GroupRow group = requireAdmin(admin, groupId);
		JoinRequestRow request = request(groupId, requestId);
		if (!"PENDING".equals(request.status())) {
			throw notPending();
		}
		groups.lockUser(request.userId());
		if (groups.isMember(groupId, request.userId())) {
			throw new ApiException(HttpStatus.CONFLICT, "ALREADY_MEMBER", "Esta pessoa já participa do grupo.");
		}
		if (groups.countMemberships(request.userId())
				>= PlanLimits.forUser(request.userId()).totalGroups()) {
			throw new ApiException(HttpStatus.CONFLICT, "GROUP_LIMIT_REACHED",
					"Esta pessoa atingiu o limite de grupos do plano dela.");
		}
		Instant now = clock.instant();
		if (!groups.decideRequest(requestId, "APPROVED", admin.id(), now)) {
			throw notPending();
		}
		groups.insertMembership(groupId, request.userId(), MEMBER, now);
		events.publishEvent(new GroupEvents.JoinApproved(groupId, group.name(), request.userId()));
		String name = users.displayNames(List.of(request.userId())).get(request.userId());
		return new Member(request.userId(), name, MEMBER, now, null);
	}

	void decline(AuthenticatedUser admin, UUID groupId, UUID requestId) {
		requireAdmin(admin, groupId);
		request(groupId, requestId);
		if (!groups.decideRequest(requestId, "DECLINED", admin.id(), clock.instant())) {
			throw notPending();
		}
	}

	// ----- auxiliares -----

	private GroupRow find(AuthenticatedUser user, UUID groupId) {
		return groups.findGroup(groupId, user.id())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GROUP_NOT_FOUND",
						"Grupo não encontrado."));
	}

	private GroupRow requireAdmin(AuthenticatedUser user, UUID groupId) {
		GroupRow group = find(user, groupId);
		if (!ADMIN.equals(group.myRole())) {
			throw notAdmin();
		}
		return group;
	}

	private InviteRow activeInvite(String token) {
		InviteRow invite = groups.findInviteByToken(token)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "INVITE_NOT_FOUND",
						"Convite não encontrado."));
		boolean revoked = invite.revokedAt() != null;
		boolean expired = invite.expiresAt() != null && !clock.instant().isBefore(invite.expiresAt());
		if (revoked || expired) {
			throw new ApiException(HttpStatus.GONE, "INVITE_EXPIRED", "Este convite não está mais válido.");
		}
		return invite;
	}

	private JoinRequestRow request(UUID groupId, UUID requestId) {
		return groups.findRequest(groupId, requestId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND",
						"Pedido não encontrado."));
	}

	private Invite inviteView(InviteRow row) {
		return new Invite(row.id(), row.token(), inviteUrl(row.token()), row.createdAt(), row.expiresAt(),
				row.createdBy());
	}

	private String inviteUrl(String token) {
		return frontendUrl + "/convite/" + token;
	}

	private static Group view(GroupRow row) {
		return new Group(row.id(), row.name(), row.description(), null, row.kind(), row.createdAt(),
				row.myRole(), false, false, null, row.calendarEnabled(), row.memberCount(), 0, null);
	}

	private static String cursorOf(GroupRow row) {
		return new Cursor(row.createdAt(), row.id()).encode();
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

	private static ApiException notAdmin() {
		return new ApiException(HttpStatus.FORBIDDEN, "NOT_GROUP_ADMIN",
				"Só administradores podem fazer isso.");
	}

	private static ApiException memberNotFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "Esta pessoa não participa do grupo.");
	}

	private static ApiException notPending() {
		return new ApiException(HttpStatus.CONFLICT, "REQUEST_NOT_PENDING", "Este pedido já foi decidido.");
	}
}
