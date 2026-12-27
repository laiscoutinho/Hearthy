package com.hearthy.groups.internal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Formatos de entrada e saída do módulo groups, como em docs/api/openapi.yaml. */
final class GroupViews {

	private GroupViews() {
	}

	record GroupInput(
			@NotBlank @Size(min = 1, max = 60) String name,
			@Size(max = 280) String description,
			@Pattern(regexp = "COUPLE|FRIENDS") String kind) {
	}

	record SettingsInput(
			@NotNull Boolean membersCanInvite,
			@jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(8760)
			Integer inviteLinkTtlHours) {
	}

	record TransferInput(@NotNull UUID userId) {
	}

	record Group(UUID id, String name, String description, String imageUrl, String kind, Instant createdAt,
			String myRole, boolean archived, boolean pinned, Integer myOrder, boolean calendarEnabled,
			int memberCount, int unreadCount, Instant lastInteractionAt) {
	}

	record GroupPage(List<Group> data, String nextCursor) {
	}

	record Settings(boolean membersCanInvite, Integer inviteLinkTtlHours) {
	}

	record Member(UUID userId, String displayName, String role, Instant joinedAt, Instant lastActiveAt) {
	}

	record MemberPage(List<Member> data, String nextCursor) {
	}

	record Invite(UUID id, String token, String url, Instant createdAt, Instant expiresAt, UUID createdBy) {
	}

	record InviteList(List<Invite> data) {
	}

	record InvitePreview(String groupName, int memberCount, String kind, Instant expiresAt) {
	}

	record JoinRequestUser(UUID userId, String displayName) {
	}

	record JoinRequest(UUID id, String status, Instant createdAt, JoinRequestUser user) {
	}

	record JoinRequestPage(List<JoinRequest> data, String nextCursor) {
	}
}
