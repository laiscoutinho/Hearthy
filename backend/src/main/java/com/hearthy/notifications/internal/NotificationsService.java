package com.hearthy.notifications.internal;

import com.hearthy.groups.api.GroupEvents;
import com.hearthy.identity.api.AuthenticatedUser;
import com.hearthy.identity.api.UserDirectory;
import com.hearthy.notifications.api.NotificationChannel;
import com.hearthy.notifications.api.NotificationType;
import com.hearthy.notifications.internal.NotificationViews.Notification;
import com.hearthy.notifications.internal.NotificationViews.NotificationPage;
import com.hearthy.notifications.internal.NotificationsRepository.NotificationRow;
import com.hearthy.notifications.internal.NotificationsRepository.PreferenceRow;
import com.hearthy.platform.ApiException;
import com.hearthy.platform.Cursor;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Entrega e caixa de entrada. Cada tipo é enviado conforme a preferência global da pessoa
 * (vale para todos os grupos). Eventos de grupos chegam pelo listener, na mesma transação.
 */
@Service
@Transactional
public class NotificationsService {

	private final NotificationsRepository repository;
	private final UserDirectory users;
	private final NotificationMailer mailer;
	private final Clock clock;

	NotificationsService(NotificationsRepository repository, UserDirectory users, NotificationMailer mailer,
			Clock clock) {
		this.repository = repository;
		this.users = users;
		this.mailer = mailer;
		this.clock = clock;
	}

	// ----- entrega -----

	/**
	 * Convite por e-mail: vai só por e-mail, porque a pessoa pode ainda não ter conta.
	 * Não passa pelas preferências, por ser o único caminho de entrada em grupo fechado.
	 */
	@EventListener
	public void onEmailInvited(GroupEvents.EmailInvited event) {
		mailer.sendInvite(event.email(), "Convite para o grupo " + event.groupName(),
				event.inviterName() + " convidou você para o grupo " + event.groupName()
						+ " no Hearthy.\n\nPara entrar, abra o link com o e-mail desta conta: " + event.url());
	}

	/** Entrega a cada destinatário conforme as preferências dele. */
	void notify(NotificationType type, List<UUID> recipients, String title, String body, UUID groupId) {
		Instant now = clock.instant();
		for (UUID recipient : recipients) {
			Map<NotificationChannel, Boolean> channels = effective(recipient, type);
			if (channels.get(NotificationChannel.IN_APP)) {
				repository.insert(UUID.randomUUID(), recipient, type.name(), title, body, groupId, now);
			}
			if (channels.get(NotificationChannel.EMAIL)) {
				users.contact(recipient).ifPresent(contact -> mailer.send(contact, title, body));
			}
		}
	}

	// ----- caixa de entrada -----

	NotificationPage list(AuthenticatedUser user, boolean unreadOnly, String cursor, int limit) {
		Cursor after = cursor == null ? null : Cursor.decode(cursor);
		List<NotificationRow> rows = repository.list(user.id(), unreadOnly,
				after == null ? null : after.at(), after == null ? null : after.id(), limit + 1);
		boolean more = rows.size() > limit;
		List<Notification> data = rows.stream().limit(limit).map(NotificationsService::view).toList();
		String next = more ? new Cursor(rows.get(limit - 1).createdAt(), rows.get(limit - 1).id()).encode() : null;
		return new NotificationPage(data, next);
	}

	void markRead(AuthenticatedUser user, UUID id) {
		if (!repository.markRead(user.id(), id, clock.instant())) {
			throw new ApiException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND", "Notificação não encontrada.");
		}
	}

	void markAllRead(AuthenticatedUser user) {
		repository.markAllRead(user.id(), clock.instant());
	}

	// ----- preferências -----

	/** Valores efetivos de todos os tipos e canais. Ausente no banco significa o padrão. */
	Map<String, Map<String, Boolean>> preferences(AuthenticatedUser user) {
		Map<String, Map<String, Boolean>> result = new LinkedHashMap<>();
		for (NotificationType type : NotificationType.values()) {
			Map<NotificationChannel, Boolean> channels = effective(user.id(), type);
			Map<String, Boolean> byChannel = new LinkedHashMap<>();
			for (NotificationChannel channel : NotificationChannel.values()) {
				byChannel.put(channel.name(), channels.get(channel));
			}
			result.put(type.name(), byChannel);
		}
		return result;
	}

	/**
	 * Substitui as preferências da pessoa pelo que foi enviado. Canal ou tipo omitido volta ao padrão.
	 * Só guarda o que difere do padrão. Tipos obrigatórios não podem ser desligados.
	 */
	Map<String, Map<String, Boolean>> replacePreferences(AuthenticatedUser user,
			Map<String, Map<String, Boolean>> input) {
		Map<NotificationType, Map<NotificationChannel, Boolean>> parsed = parse(input);
		repository.deletePreferences(user.id());
		for (Map.Entry<NotificationType, Map<NotificationChannel, Boolean>> byType : parsed.entrySet()) {
			for (Map.Entry<NotificationChannel, Boolean> byChannel : byType.getValue().entrySet()) {
				NotificationType type = byType.getKey();
				NotificationChannel channel = byChannel.getKey();
				boolean value = byChannel.getValue();
				if (value != NotificationPolicy.defaultEnabled(type, channel)) {
					repository.insertPreference(user.id(), type.name(), channel.name(), value);
				}
			}
		}
		return preferences(user);
	}

	private Map<NotificationType, Map<NotificationChannel, Boolean>> parse(Map<String, Map<String, Boolean>> input) {
		Map<NotificationType, Map<NotificationChannel, Boolean>> parsed = new EnumMap<>(NotificationType.class);
		if (input == null) {
			throw badRequest();
		}
		for (Map.Entry<String, Map<String, Boolean>> byType : input.entrySet()) {
			NotificationType type = enumOrNull(NotificationType.class, byType.getKey());
			if (type == null || byType.getValue() == null) {
				throw badRequest();
			}
			Map<NotificationChannel, Boolean> channels = new EnumMap<>(NotificationChannel.class);
			for (Map.Entry<String, Boolean> byChannel : byType.getValue().entrySet()) {
				NotificationChannel channel = enumOrNull(NotificationChannel.class, byChannel.getKey());
				if (channel == null || byChannel.getValue() == null) {
					throw badRequest();
				}
				if (!byChannel.getValue() && NotificationPolicy.isMandatory(type, channel)) {
					throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "PREFERENCE_NOT_CHANGEABLE",
							"Este aviso não pode ser desligado.");
				}
				channels.put(channel, byChannel.getValue());
			}
			parsed.put(type, channels);
		}
		return parsed;
	}

	private Map<NotificationChannel, Boolean> effective(UUID userId, NotificationType type) {
		Map<NotificationChannel, Boolean> values = new EnumMap<>(NotificationChannel.class);
		for (NotificationChannel channel : NotificationChannel.values()) {
			values.put(channel, NotificationPolicy.defaultEnabled(type, channel));
		}
		for (PreferenceRow row : repository.preferences(userId)) {
			if (row.type().equals(type.name())) {
				values.put(NotificationChannel.valueOf(row.channel()), row.enabled());
			}
		}
		return values;
	}

	private static <E extends Enum<E>> E enumOrNull(Class<E> type, String name) {
		for (E value : type.getEnumConstants()) {
			if (value.name().equals(name)) {
				return value;
			}
		}
		return null;
	}

	private static ApiException badRequest() {
		return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Preferências inválidas.");
	}

	private static Notification view(NotificationRow row) {
		return new Notification(row.id(), row.type(), row.title(), row.body(), row.groupId(),
				row.readAt() != null, row.createdAt());
	}
}
