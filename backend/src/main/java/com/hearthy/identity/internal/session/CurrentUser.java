package com.hearthy.identity.internal.session;

import java.time.Instant;
import java.util.UUID;

/** Usuário autenticado pela sessão desta requisição. */
public record CurrentUser(UUID id, String email, String displayName, boolean emailVerified, Instant createdAt,
		boolean termsAccepted, String backgroundKey, Instant avatarUpdatedAt, String planKey) {
}
