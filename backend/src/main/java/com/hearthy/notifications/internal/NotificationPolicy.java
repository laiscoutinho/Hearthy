package com.hearthy.notifications.internal;

import com.hearthy.notifications.api.NotificationChannel;
import com.hearthy.notifications.api.NotificationType;
import java.util.Set;

/**
 * Padrões e regras fixas de cada tipo. Padrão: no app, sim; e-mail, não.
 * Avisos de exclusão e de conta bloqueada chegam sempre, por e-mail e no app (contexto do projeto, seção 10).
 */
final class NotificationPolicy {

	static final Set<NotificationType> MANDATORY = Set.of(
			NotificationType.DELETION_WARNING, NotificationType.ACCOUNT_LOCKED);

	private NotificationPolicy() {
	}

	static boolean defaultEnabled(NotificationType type, NotificationChannel channel) {
		if (MANDATORY.contains(type)) {
			return true;
		}
		return channel == NotificationChannel.IN_APP;
	}

	static boolean isMandatory(NotificationType type, NotificationChannel channel) {
		return MANDATORY.contains(type);
	}
}
