package com.hearthy.identity.internal;

import java.time.Instant;
import java.util.UUID;

/** Usuário autenticado pela sessão desta requisição. */
record CurrentUser(UUID id, String email, String displayName, boolean emailVerified, Instant createdAt) {
}
