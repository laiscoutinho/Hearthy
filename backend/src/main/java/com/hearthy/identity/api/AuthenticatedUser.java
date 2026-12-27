package com.hearthy.identity.api;

import java.util.UUID;

/** Pessoa autenticada com e-mail verificado, entregue aos controllers de outros módulos. */
public record AuthenticatedUser(UUID id, String displayName) {
}
