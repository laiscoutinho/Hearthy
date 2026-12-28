package com.hearthy.groups.internal.onboarding;

import com.hearthy.groups.internal.GroupsService;

import com.hearthy.groups.internal.GroupViews.Group;
import com.hearthy.groups.internal.GroupViews.GroupInput;
import com.hearthy.groups.internal.onboarding.OnboardingController.CompleteResponse;
import com.hearthy.groups.internal.onboarding.OnboardingController.OnboardingView;
import com.hearthy.groups.internal.onboarding.OnboardingController.TemplateView;
import com.hearthy.groups.internal.onboarding.OnboardingRepository.OnboardingRow;
import com.hearthy.identity.api.AuthenticatedUser;
import com.hearthy.platform.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Onboarding: a pessoa diz para que quer o app (casal ou amigos) e, ao concluir, o app cria
 * o primeiro grupo a partir do template correspondente. Pode pular: nesse caso nenhum grupo é criado.
 */
@Service
public class OnboardingService {

	/** Templates oferecidos. Casal tem tom carinhoso; amigos, neutro. */
	public static final List<TemplateView> TEMPLATES = List.of(
			new TemplateView("casal", "COUPLE", "Nosso cantinho", "AFFECTIONATE", true),
			new TemplateView("amigos", "FRIENDS", "Turma", "NEUTRAL", false));

	private final OnboardingRepository onboarding;
	private final GroupsService groups;
	private final Clock clock;

	public OnboardingService(OnboardingRepository onboarding, GroupsService groups, Clock clock) {
		this.onboarding = onboarding;
		this.groups = groups;
		this.clock = clock;
	}

	public List<TemplateView> templates() {
		return TEMPLATES;
	}

	public OnboardingView get(UUID userId) {
		return view(onboarding.find(userId));
	}

	public OnboardingView answer(UUID userId, String purpose) {
		if (isCompleted(userId)) {
			throw alreadyCompleted();
		}
		onboarding.saveAnswer(userId, purpose, clock.instant());
		return get(userId);
	}

	@Transactional
	public CompleteResponse complete(AuthenticatedUser user, Boolean createFirstGroup, String groupName) {
		Optional<OnboardingRow> row = onboarding.find(user.id());
		if (row.map(OnboardingRow::completedAt).isPresent()) {
			throw alreadyCompleted();
		}
		Group group = null;
		boolean create = createFirstGroup == null || createFirstGroup;
		if (create && row.map(OnboardingRow::purpose).isPresent()) {
			TemplateView template = templateFor(row.get().purpose());
			String name = groupName == null || groupName.isBlank() ? template.name() : groupName.strip();
			group = groups.create(user, new GroupInput(name, null, template.kind(), "CLOSED"));
		}
		Instant now = clock.instant();
		onboarding.markCompleted(user.id(), now);
		return new CompleteResponse(get(user.id()), group);
	}

	private boolean isCompleted(UUID userId) {
		return onboarding.find(userId).map(OnboardingRow::completedAt).isPresent();
	}

	private static TemplateView templateFor(String kind) {
		return TEMPLATES.stream().filter(t -> t.kind().equals(kind)).findFirst()
				.orElseThrow(() -> new IllegalStateException("Sem template para " + kind));
	}

	private static OnboardingView view(Optional<OnboardingRow> row) {
		return new OnboardingView(row.map(OnboardingRow::completedAt).isPresent(),
				row.map(OnboardingRow::purpose).orElse(null));
	}

	private static ApiException alreadyCompleted() {
		return new ApiException(HttpStatus.CONFLICT, "ONBOARDING_ALREADY_COMPLETED", "Você já concluiu o onboarding.");
	}
}
