package com.hearthy.groups.internal;

import com.hearthy.groups.internal.invites.InviteTokens;

import com.hearthy.groups.api.GroupEvents;
import com.hearthy.groups.internal.GroupViews.EmailInviteList;
import com.hearthy.groups.internal.GroupViews.EmailInviteResult;
import com.hearthy.groups.internal.GroupViews.Group;
import com.hearthy.groups.internal.GroupViews.GroupInput;
import com.hearthy.groups.internal.GroupViews.GroupPage;
import com.hearthy.groups.internal.GroupViews.Invite;
import com.hearthy.groups.internal.GroupViews.InvitePreview;
import com.hearthy.groups.internal.GroupViews.Member;
import com.hearthy.groups.internal.GroupViews.MemberPage;
import com.hearthy.groups.internal.GroupViews.Settings;
import com.hearthy.groups.internal.GroupViews.SettingsInput;
import com.hearthy.groups.internal.GroupsRepository.GroupRow;
import com.hearthy.groups.internal.GroupsRepository.InviteRow;
import com.hearthy.groups.internal.GroupsRepository.ListCursor;
import com.hearthy.groups.internal.GroupsRepository.MembershipRow;
import com.hearthy.identity.api.AuthenticatedUser;
import com.hearthy.identity.api.UserDirectory;
import com.hearthy.platform.ApiException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras do módulo groups. Quem não participa do grupo recebe 404 GROUP_NOT_FOUND,
 * para não revelar que o grupo existe. Operações de administrador respondem 403 NOT_GROUP_ADMIN.
 *
 * Grupo fechado: entra só quem recebe convite por e-mail, e o e-mail da conta precisa ser o convidado.
 * Grupo público: quem tem o link entra direto, sem aprovação.
 * Participantes mais convites por e-mail em aberto somam no máximo 50. Com menos de 2 participantes,
 * o grupo aparece como WAITING_MEMBERS.
 */
@Service
@Transactional
public class GroupsService {

	/** Posição de grupo sem ordem escolhida: vai para o fim (mesmo valor usado no SQL). */
	private static final int NO_ORDER = Integer.MAX_VALUE;

	public static final String ADMIN = "ADMIN";
	public static final String MEMBER = "MEMBER";
	public static final String CLOSED = "CLOSED";
	public static final String PUBLIC = "PUBLIC";
	public static final int DEFAULT_INVITE_TTL_HOURS = 168;
	public static final int EMAIL_INVITE_TTL_HOURS = 168;
	public static final int MIN_ACTIVE_MEMBERS = 2;
	public static final int MAX_MEMBERS = 50;

	private static final java.util.regex.Pattern EMAIL_PATTERN =
			java.util.regex.Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

	private final GroupsRepository groups;
	private final UserDirectory users;
	private final ApplicationEventPublisher events;
	private final Clock clock;
	private final String frontendUrl;

	public GroupsService(GroupsRepository groups, UserDirectory users, ApplicationEventPublisher events, Clock clock,
			@Value("${hearthy.web.frontend-url}") String frontendUrl) {
		this.groups = groups;
		this.users = users;
		this.events = events;
		this.clock = clock;
		this.frontendUrl = frontendUrl;
	}

	// ----- grupos -----

	public Group create(AuthenticatedUser user, GroupInput input) {
		if (input.kind() == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Campos inválidos: kind");
		}
		groups.lockUser(user.id());
		PlanLimits limits = PlanLimits.of(groups.planKey(user.id()));
		if (groups.countCreatedGroups(user.id()) >= limits.createdGroups()
				|| groups.countMemberships(user.id()) >= limits.totalGroups()) {
			throw new ApiException(HttpStatus.CONFLICT, "GROUP_LIMIT_REACHED",
					"Seu plano atual não permite criar mais grupos.");
		}
		UUID id = UUID.randomUUID();
		Instant now = clock.instant();
		String visibility = input.visibility() == null ? CLOSED : input.visibility();
		groups.insertGroup(id, input.name().strip(), blankToNull(input.description()), input.kind(), visibility,
				user.id(), now);
		groups.insertMembership(id, user.id(), ADMIN, now);
		return view(find(user, id));
	}

	public GroupViews.PlanStatus planStatus(AuthenticatedUser user) {
		PlanLimits limits = PlanLimits.of(groups.planKey(user.id()));
		return new GroupViews.PlanStatus(limits.key(), groups.countCreatedGroups(user.id()), limits.createdGroups(),
				groups.countMemberships(user.id()), limits.totalGroups());
	}

	public GroupPage list(AuthenticatedUser user, String cursor, int limit) {
		ListCursor after = cursor == null ? null : decodeCursor(cursor);
		List<GroupRow> rows = groups.listGroups(user.id(), after, limit + 1);
		boolean more = rows.size() > limit;
		List<Group> data = rows.stream().limit(limit).map(GroupsService::view).toList();
		String next = more ? cursorOf(rows.get(limit - 1)) : null;
		return new GroupPage(data, next);
	}

	/** Guarda a ordem escolhida na listagem. Ids de grupos de que a pessoa não participa são ignorados. */
	public void saveOrder(AuthenticatedUser user, List<UUID> groupIds) {
		groups.replaceOrder(user.id(), groupIds);
	}

	public Group get(AuthenticatedUser user, UUID groupId) {
		return view(find(user, groupId));
	}

	public Group update(AuthenticatedUser user, UUID groupId, GroupInput input) {
		GroupRow current = find(user, groupId);
		// Descrição ausente mantém a atual; "" (ou espaços) limpa a descrição.
		String description = input.description() == null ? current.description() : blankToNull(input.description());
		String visibility = input.visibility() == null ? current.visibility() : input.visibility();
		groups.updateGroup(groupId, input.name().strip(), description, visibility, clock.instant());
		return view(find(user, groupId));
	}

	public void delete(AuthenticatedUser user, UUID groupId) {
		requireAdmin(user, groupId);
		groups.softDeleteGroup(groupId, clock.instant());
	}

	/**
	 * Sai do grupo. Último membro: o grupo é encerrado. O criador só sai depois de haver outro administrador.
	 * Se quem sai é o único administrador e não é o criador, o membro mais antigo vira administrador.
	 */
	public void leave(AuthenticatedUser user, UUID groupId) {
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
	public void grantAdmin(AuthenticatedUser user, UUID groupId, UUID targetId) {
		requireAdmin(user, groupId);
		String role = groups.roleOf(groupId, targetId)
				.orElseThrow(() -> memberNotFound());
		if (!ADMIN.equals(role)) {
			groups.setRole(groupId, targetId, ADMIN);
		}
	}

	public Settings updateSettings(AuthenticatedUser user, UUID groupId, SettingsInput input) {
		requireAdmin(user, groupId);
		groups.updateSettings(groupId, input.membersCanInvite(), input.inviteLinkTtlHours(), clock.instant());
		GroupRow group = find(user, groupId);
		return new Settings(group.membersCanInvite(), group.inviteTtlHours());
	}

	// ----- membros -----

	public MemberPage members(AuthenticatedUser user, UUID groupId) {
		find(user, groupId);
		List<MembershipRow> rows = groups.members(groupId);
		Map<UUID, String> names = users.displayNames(rows.stream().map(MembershipRow::userId).toList());
		List<Member> data = rows.stream()
				.map(row -> new Member(row.userId(), names.get(row.userId()), row.role(), row.joinedAt(), null))
				.toList();
		return new MemberPage(data, null);
	}

	public void removeMember(AuthenticatedUser user, UUID groupId, UUID targetId) {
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

	/** Convite pelo link. Só existe em grupo público: grupo fechado convida por e-mail. */
	public Invite createInvite(AuthenticatedUser user, UUID groupId) {
		GroupRow group = find(user, groupId);
		if (!ADMIN.equals(group.myRole()) && !group.membersCanInvite()) {
			throw notAdmin();
		}
		if (!PUBLIC.equals(group.visibility())) {
			throw new ApiException(HttpStatus.CONFLICT, "GROUP_NOT_PUBLIC",
					"Convite por link só existe em grupo público. Convide por e-mail.");
		}
		UUID id = UUID.randomUUID();
		Instant now = clock.instant();
		Instant expiresAt = group.inviteTtlHours() == null ? null
				: now.plusSeconds(group.inviteTtlHours() * 3600L);
		String token = InviteTokens.generate();
		groups.insertInvite(id, groupId, token, user.id(), now, expiresAt, null);
		return new Invite(id, token, inviteUrl(token), now, expiresAt, user.id(), null);
	}

	/**
	 * Convites por e-mail. E-mails inválidos e já convidados voltam com status próprio, sem erro.
	 * Quem passa do limite de 50 (participantes mais convites em aberto) recebe 409 GROUP_FULL.
	 */
	public EmailInviteList inviteByEmail(AuthenticatedUser user, UUID groupId, List<String> emails) {
		groups.lockGroup(groupId);
		GroupRow group = find(user, groupId);
		if (!ADMIN.equals(group.myRole()) && !group.membersCanInvite()) {
			throw notAdmin();
		}
		Instant now = clock.instant();
		groups.revokeExpiredEmailInvites(groupId, now);
		Set<String> open = new LinkedHashSet<>(groups.openInviteEmails(groupId));

		List<String> normalized = emails.stream().map(GroupsService::normalizeEmail).toList();
		long fresh = normalized.stream()
				.filter(GroupsService::isValidEmail)
				.distinct()
				.filter(email -> !open.contains(email))
				.count();
		if (groups.seatsTaken(groupId) + fresh > MAX_MEMBERS) {
			throw new ApiException(HttpStatus.CONFLICT, "GROUP_FULL",
					"O grupo pode ter no máximo " + MAX_MEMBERS + " participantes e convites em aberto.");
		}

		List<EmailInviteResult> results = new ArrayList<>();
		for (int i = 0; i < normalized.size(); i++) {
			String email = normalized.get(i);
			String raw = emails.get(i);
			if (!isValidEmail(email)) {
				results.add(new EmailInviteResult(raw, "INVALID", null));
			} else if (open.contains(email)) {
				results.add(new EmailInviteResult(email, "ALREADY_INVITED", null));
			} else {
				Invite invite = createEmailInvite(user, group, email, now);
				open.add(email);
				results.add(new EmailInviteResult(email, "INVITED", invite));
			}
		}
		return new EmailInviteList(results);
	}

	private Invite createEmailInvite(AuthenticatedUser user, GroupRow group, String email, Instant now) {
		UUID id = UUID.randomUUID();
		Instant expiresAt = now.plusSeconds(EMAIL_INVITE_TTL_HOURS * 3600L);
		String token = InviteTokens.generate();
		String url = inviteUrl(token);
		groups.insertInvite(id, group.id(), token, user.id(), now, expiresAt, email);
		events.publishEvent(new GroupEvents.EmailInvited(group.id(), group.name(), user.displayName(), email, url));
		return new Invite(id, token, url, now, expiresAt, user.id(), email);
	}

	public List<Invite> invites(AuthenticatedUser user, UUID groupId) {
		requireAdmin(user, groupId);
		return groups.activeInvites(groupId).stream().map(this::inviteView).toList();
	}

	public void revokeInvite(AuthenticatedUser user, UUID groupId, UUID inviteId) {
		requireAdmin(user, groupId);
		if (!groups.revokeInvite(groupId, inviteId, clock.instant())) {
			throw new ApiException(HttpStatus.NOT_FOUND, "INVITE_NOT_FOUND", "Convite não encontrado.");
		}
	}

	public InvitePreview preview(AuthenticatedUser user, String token) {
		InviteRow invite = activeInvite(token);
		return new InvitePreview(invite.groupName(), groups.memberCount(invite.groupId()), invite.kind(),
				invite.expiresAt());
	}

	/**
	 * Entra no grupo pelo convite. Convite por link: direto, em grupo público.
	 * Convite por e-mail: só a conta com esse e-mail; o convite passa a ser usado e não serve de novo.
	 */
	public Group join(AuthenticatedUser user, String token) {
		InviteRow invite = activeInvite(token);
		if (groups.isMember(invite.groupId(), user.id())) {
			throw new ApiException(HttpStatus.CONFLICT, "ALREADY_MEMBER", "Você já participa deste grupo.");
		}
		groups.lockGroup(invite.groupId());
		groups.lockUser(user.id());
		Instant now = clock.instant();
		boolean byEmail = invite.email() != null;
		if (byEmail && !invite.email().equalsIgnoreCase(accountEmail(user))) {
			throw new ApiException(HttpStatus.FORBIDDEN, "INVITE_OTHER_EMAIL",
					"Este convite foi enviado para outro e-mail.");
		}
		if (groups.countMemberships(user.id()) >= PlanLimits.of(groups.planKey(user.id())).totalGroups()) {
			throw new ApiException(HttpStatus.CONFLICT, "GROUP_LIMIT_REACHED",
					"Seu plano atual não permite entrar em mais grupos.");
		}
		if (byEmail) {
			// O convite já ocupa uma vaga no limite: trocar convite por participação não muda a conta.
			if (!groups.acceptEmailInvite(invite.id(), user.id(), now)) {
				throw new ApiException(HttpStatus.GONE, "INVITE_EXPIRED", "Este convite não está mais válido.");
			}
		} else if (groups.seatsTaken(invite.groupId()) >= MAX_MEMBERS) {
			throw new ApiException(HttpStatus.CONFLICT, "GROUP_FULL",
					"Este grupo já atingiu o limite de " + MAX_MEMBERS + " participantes.");
		}
		groups.insertMembership(invite.groupId(), user.id(), MEMBER, now);
		return view(find(user, invite.groupId()));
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
		boolean used = invite.acceptedAt() != null;
		boolean expired = invite.expiresAt() != null && !clock.instant().isBefore(invite.expiresAt());
		// Convite pelo link só vale enquanto o grupo for público.
		boolean closedForLink = invite.email() == null && !PUBLIC.equals(invite.visibility());
		if (revoked || used || expired || closedForLink) {
			throw new ApiException(HttpStatus.GONE, "INVITE_EXPIRED", "Este convite não está mais válido.");
		}
		return invite;
	}

	private String accountEmail(AuthenticatedUser user) {
		return users.contact(user.id()).map(UserDirectory.Contact::email).orElse("");
	}

	private Invite inviteView(InviteRow row) {
		return new Invite(row.id(), row.token(), inviteUrl(row.token()), row.createdAt(), row.expiresAt(),
				row.createdBy(), row.email());
	}

	private String inviteUrl(String token) {
		return frontendUrl + "/convite/" + token;
	}

	private static Group view(GroupRow row) {
		String status = row.memberCount() >= MIN_ACTIVE_MEMBERS ? "ACTIVE" : "WAITING_MEMBERS";
		return new Group(row.id(), row.name(), row.description(), null, row.kind(), row.createdAt(),
				row.myRole(), false, false, row.myOrder(), row.calendarEnabled(), row.memberCount(), 0, null,
				row.visibility(), status, MAX_MEMBERS, row.memberCount() + row.pendingInvites());
	}

	private static String cursorOf(GroupRow row) {
		return encodeCursor(new ListCursor(row.myOrder() == null ? NO_ORDER : row.myOrder(), row.createdAt(), row.id()));
	}

	/** Cursor opaco da listagem: ordem, criação e id, em base64. Não concede acesso, só marca onde a página seguinte começa. */
	static String encodeCursor(ListCursor cursor) {
		String raw = cursor.order() + "|" + cursor.createdAt() + "|" + cursor.id();
		return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
	}

	static ListCursor decodeCursor(String value) {
		try {
			String[] parts = new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8).split("\\|");
			return new ListCursor(Integer.parseInt(parts[0]), Instant.parse(parts[1]), UUID.fromString(parts[2]));
		} catch (IllegalArgumentException | ArrayIndexOutOfBoundsException | DateTimeParseException e) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Cursor inválido.");
		}
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

	private static String normalizeEmail(String value) {
		return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
	}

	private static boolean isValidEmail(String email) {
		return email.length() <= 254 && EMAIL_PATTERN.matcher(email).matches();
	}

	private static ApiException notAdmin() {
		return new ApiException(HttpStatus.FORBIDDEN, "NOT_GROUP_ADMIN",
				"Só administradores podem fazer isso.");
	}

	private static ApiException memberNotFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "Esta pessoa não participa do grupo.");
	}
}
