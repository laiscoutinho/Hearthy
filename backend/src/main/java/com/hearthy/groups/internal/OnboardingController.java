package com.hearthy.groups.internal;

import com.hearthy.groups.internal.GroupViews.Group;
import com.hearthy.identity.api.Authenticated;
import com.hearthy.identity.api.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Rotas do onboarding e dos templates de grupo (o template de grupo é público). */
@Validated
@RestController
class OnboardingController {

	record OnboardingView(boolean completed, String purpose) {
	}

	record AnswerInput(@NotBlank @Pattern(regexp = "COUPLE|FRIENDS") String purpose) {
	}

	record CompleteInput(Boolean createFirstGroup, @Size(max = 60) String groupName) {
	}

	record CompleteResponse(OnboardingView onboarding, Group group) {
	}

	record TemplateView(String id, String kind, String name, String defaultTone, boolean calendarEnabledByDefault) {
	}

	record TemplateList(List<TemplateView> data) {
	}

	private final OnboardingService service;

	OnboardingController(OnboardingService service) {
		this.service = service;
	}

	@GetMapping("/v1/me/onboarding")
	OnboardingView get(@Authenticated AuthenticatedUser user) {
		return service.get(user.id());
	}

	@PutMapping("/v1/me/onboarding")
	OnboardingView answer(@Authenticated AuthenticatedUser user, @Valid @RequestBody AnswerInput input) {
		return service.answer(user.id(), input.purpose());
	}

	@PostMapping("/v1/me/onboarding/complete")
	CompleteResponse complete(@Authenticated AuthenticatedUser user,
			@Valid @RequestBody(required = false) CompleteInput input) {
		CompleteInput body = input == null ? new CompleteInput(null, null) : input;
		return service.complete(user, body.createFirstGroup(), body.groupName());
	}

	@GetMapping("/v1/group-templates")
	TemplateList templates() {
		return new TemplateList(service.templates());
	}
}
