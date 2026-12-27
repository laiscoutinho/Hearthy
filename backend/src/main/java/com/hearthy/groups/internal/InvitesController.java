package com.hearthy.groups.internal;

import com.hearthy.groups.internal.GroupViews.InvitePreview;
import com.hearthy.groups.internal.GroupViews.JoinRequest;
import com.hearthy.identity.api.Authenticated;
import com.hearthy.identity.api.AuthenticatedUser;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Convites pelo link. Exige sessão com e-mail verificado: o link não revela o grupo a anônimos. */
@Validated
@RestController
@RequestMapping("/v1/invites/{token}")
class InvitesController {

	private static final String TOKEN_PATTERN = "^[A-Za-z0-9_-]{32,64}$";

	private final GroupsService groups;

	InvitesController(GroupsService groups) {
		this.groups = groups;
	}

	@GetMapping
	InvitePreview preview(@Authenticated AuthenticatedUser user, @PathVariable @Pattern(regexp = TOKEN_PATTERN) String token) {
		return groups.preview(user, token);
	}

	@PostMapping("/requests")
	@ResponseStatus(HttpStatus.ACCEPTED)
	JoinRequest requestJoin(@Authenticated AuthenticatedUser user,
			@PathVariable @Pattern(regexp = TOKEN_PATTERN) String token) {
		return groups.requestJoin(user, token);
	}
}
