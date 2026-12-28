package com.hearthy.groups.internal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Formatos de entrada e saída do módulo groups, como em docs/api/openapi.yaml. */
public final class GroupViews {

	private GroupViews() {
	}

	public record GroupInput(
			@NotBlank @Size(min = 1, max = 60) String name,
			@Size(max = 280) String description,
			@Pattern(regexp = "COUPLE|FRIENDS") String kind,
			@Pattern(regexp = "CLOSED|PUBLIC") String visibility) {
	}

	public record SettingsInput(
			@NotNull Boolean membersCanInvite,
			@jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(8760)
			Integer inviteLinkTtlHours) {
	}

	public record TransferInput(@NotNull UUID userId) {
	}

	/**
	 * Grupo na resposta. status: ACTIVE com pelo menos 2 participantes, WAITING_MEMBERS antes disso.
	 * seatsTaken conta participantes mais convites por e-mail em aberto; o limite é maxMembers.
	 */
	public record Group(UUID id, String name, String description, String imageUrl, String kind, Instant createdAt,
			String myRole, boolean archived, boolean pinned, Integer myOrder, boolean calendarEnabled,
			int memberCount, int unreadCount, Instant lastInteractionAt,
			String visibility, String status, int maxMembers, int seatsTaken) {
	}

	public record GroupPage(List<Group> data, String nextCursor) {
	}

	/** Plano da conta e quanto ela já usou: grupos que criou e grupos em que participa, com os limites. */
	public record PlanStatus(String planKey, int createdGroups, int createdLimit, int totalGroups, int totalLimit) {
	}

	public record Settings(boolean membersCanInvite, Integer inviteLinkTtlHours) {
	}

	public record Member(UUID userId, String displayName, String role, Instant joinedAt, Instant lastActiveAt) {
	}

	public record MemberPage(List<Member> data, String nextCursor) {
	}

	/** Convite pelo link (email nulo) ou por e-mail (email preenchido). */
	public record Invite(UUID id, String token, String url, Instant createdAt, Instant expiresAt, UUID createdBy,
			String email) {
	}

	public record InviteList(List<Invite> data) {
	}

	public record InvitePreview(String groupName, int memberCount, String kind, Instant expiresAt) {
	}

	public record EmailInvitesInput(@NotNull @Size(min = 1, max = 50) List<String> emails) {
	}

	/** Resultado por e-mail: INVITED, ALREADY_INVITED ou INVALID. */
	public record EmailInviteResult(String email, String status, Invite invite) {
	}

	public record EmailInviteList(List<EmailInviteResult> data) {
	}
}
