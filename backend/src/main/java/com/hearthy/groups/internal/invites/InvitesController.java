package com.hearthy.groups.internal.invites;

import com.hearthy.groups.internal.GroupsService;

import com.hearthy.groups.internal.GroupViews.Group;
import com.hearthy.groups.internal.GroupViews.InvitePreview;
import com.hearthy.identity.api.Authenticated;
import com.hearthy.identity.api.AuthenticatedUser;
import jakarta.validation.constraints.Pattern;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Convites pelo link ou por e-mail. Exige sessão: o link não revela o grupo a anônimos. */
@Validated
@RestController
@RequestMapping("/v1/invites/{token}")
public class InvitesController {

	private static final String TOKEN_PATTERN = "^[A-Za-z0-9_-]{32,64}$";

	private final GroupsService groups;

	public InvitesController(GroupsService groups) {
		this.groups = groups;
	}

	@GetMapping
	public InvitePreview preview(@Authenticated AuthenticatedUser user, @PathVariable @Pattern(regexp = TOKEN_PATTERN) String token) {
		return groups.preview(user, token);
	}

	/** Entra no grupo pelo convite (link de grupo público ou convite por e-mail). */
	@PostMapping("/join")
	public Group join(@Authenticated AuthenticatedUser user,
			@PathVariable @Pattern(regexp = TOKEN_PATTERN) String token) {
		return groups.join(user, token);
	}
}
