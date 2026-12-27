package com.hearthy.notifications.internal;

import com.hearthy.identity.api.Authenticated;
import com.hearthy.identity.api.AuthenticatedUser;
import com.hearthy.notifications.internal.NotificationViews.NotificationPage;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
class NotificationsController {

	private final NotificationsService notifications;

	NotificationsController(NotificationsService notifications) {
		this.notifications = notifications;
	}

	@GetMapping("/v1/notifications")
	NotificationPage list(@Authenticated AuthenticatedUser user,
			@RequestParam(defaultValue = "false") boolean unread,
			@RequestParam(required = false) String cursor,
			@RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit) {
		return notifications.list(user, unread, cursor, limit);
	}

	@PostMapping("/v1/notifications/{notificationId}/read")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void markRead(@Authenticated AuthenticatedUser user, @PathVariable UUID notificationId) {
		notifications.markRead(user, notificationId);
	}

	@PostMapping("/v1/notifications/read-all")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void markAllRead(@Authenticated AuthenticatedUser user) {
		notifications.markAllRead(user);
	}

	@GetMapping("/v1/me/notification-preferences")
	Map<String, Map<String, Boolean>> preferences(@Authenticated AuthenticatedUser user) {
		return notifications.preferences(user);
	}

	@PutMapping("/v1/me/notification-preferences")
	Map<String, Map<String, Boolean>> replacePreferences(@Authenticated AuthenticatedUser user,
			@RequestBody Map<String, Map<String, Boolean>> body) {
		return notifications.replacePreferences(user, body);
	}
}
