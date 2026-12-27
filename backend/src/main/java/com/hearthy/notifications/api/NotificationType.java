package com.hearthy.notifications.api;

/** Tipos de notificação. Ordem e nomes seguem docs/api/openapi.yaml. */
public enum NotificationType {
	GROUP_INVITE,
	JOIN_REQUEST,
	JOIN_APPROVED,
	MESSAGE,
	POLL_CREATED,
	POLL_CLOSED,
	SPECIAL_DATE,
	LETTER_RECEIVED,
	GIFT_RECEIVED,
	OFFER_RECEIVED,
	OFFER_ACCEPTED,
	OFFER_DECLINED,
	ARCHIVE_WARNING,
	DELETION_WARNING,
	ACCOUNT_LOCKED
}
