package com.hearthy.groups.internal;

import com.hearthy.groups.internal.GroupViews.EmailInviteList;
import com.hearthy.groups.internal.GroupViews.EmailInvitesInput;
import com.hearthy.groups.internal.GroupViews.Group;
import com.hearthy.groups.internal.GroupViews.GroupInput;
import com.hearthy.groups.internal.GroupViews.GroupPage;
import com.hearthy.groups.internal.GroupViews.Invite;
import com.hearthy.groups.internal.GroupViews.InviteList;
import com.hearthy.groups.internal.GroupViews.MemberPage;
import com.hearthy.groups.internal.GroupViews.Settings;
import com.hearthy.groups.internal.GroupViews.SettingsInput;
import com.hearthy.groups.internal.GroupViews.TransferInput;
import com.hearthy.identity.api.Authenticated;
import com.hearthy.identity.api.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

@Validated
@RestController
@RequestMapping("/v1/groups")
class GroupsController {

	private final GroupsService groups;

	GroupsController(GroupsService groups) {
		this.groups = groups;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	Group create(@Authenticated AuthenticatedUser user, @Valid @RequestBody GroupInput input) {
		return groups.create(user, input);
	}

	@GetMapping("/plan")
	GroupViews.PlanStatus plan(@Authenticated AuthenticatedUser user) {
		return groups.planStatus(user);
	}

	@GetMapping
	GroupPage list(@Authenticated AuthenticatedUser user,
			@RequestParam(required = false) String cursor,
			@RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit) {
		return groups.list(user, cursor, limit);
	}

	@GetMapping("/{groupId}")
	Group get(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId) {
		return groups.get(user, groupId);
	}

	@PatchMapping("/{groupId}")
	Group update(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId,
			@Valid @RequestBody GroupInput input) {
		return groups.update(user, groupId, input);
	}

	/** Exclusão lógica: o grupo some na hora. A resposta é 202 como no contrato. */
	@DeleteMapping("/{groupId}")
	@ResponseStatus(HttpStatus.ACCEPTED)
	void delete(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId) {
		groups.delete(user, groupId);
	}

	/** Ordem que a pessoa escolheu na listagem. Vale só para ela: não muda a ordem de ninguém mais. */
	record OrderInput(@NotNull @Size(max = 100) List<UUID> groupIds) {
	}

	@PutMapping("/order")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void saveOrder(@Authenticated AuthenticatedUser user, @Valid @RequestBody OrderInput input) {
		groups.saveOrder(user, input.groupIds());
	}

	@PostMapping("/{groupId}/leave")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void leave(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId) {
		groups.leave(user, groupId);
	}

	@PutMapping("/{groupId}/admin")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void grantAdmin(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId,
			@Valid @RequestBody TransferInput input) {
		groups.grantAdmin(user, groupId, input.userId());
	}

	@PatchMapping("/{groupId}/settings")
	Settings settings(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId,
			@Valid @RequestBody SettingsInput input) {
		return groups.updateSettings(user, groupId, input);
	}

	@GetMapping("/{groupId}/members")
	MemberPage members(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId) {
		return groups.members(user, groupId);
	}

	@DeleteMapping("/{groupId}/members/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void removeMember(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId,
			@PathVariable UUID userId) {
		groups.removeMember(user, groupId, userId);
	}

	@GetMapping("/{groupId}/invites")
	InviteList invites(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId) {
		return new InviteList(groups.invites(user, groupId));
	}

	@PostMapping("/{groupId}/invites")
	@ResponseStatus(HttpStatus.CREATED)
	Invite createInvite(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId) {
		return groups.createInvite(user, groupId);
	}

	@DeleteMapping("/{groupId}/invites/{inviteId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void revokeInvite(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId,
			@PathVariable UUID inviteId) {
		groups.revokeInvite(user, groupId, inviteId);
	}

	/** Convites por e-mail para grupo fechado (ou público). Cada e-mail válido recebe um convite novo. */
	@PostMapping("/{groupId}/email-invites")
	@ResponseStatus(HttpStatus.CREATED)
	EmailInviteList emailInvites(@Authenticated AuthenticatedUser user, @PathVariable UUID groupId,
			@Valid @RequestBody EmailInvitesInput input) {
		return groups.inviteByEmail(user, groupId, input.emails());
	}
}
