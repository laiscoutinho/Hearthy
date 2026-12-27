package com.hearthy.notifications.internal;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Formatos de saída do módulo notifications, como em docs/api/openapi.yaml. */
final class NotificationViews {

	private NotificationViews() {
	}

	record Notification(UUID id, String type, String title, String body, UUID groupId, boolean read,
			Instant createdAt) {
	}

	record NotificationPage(List<Notification> data, String nextCursor) {
	}
}
