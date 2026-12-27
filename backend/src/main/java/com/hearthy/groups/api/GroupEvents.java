package com.hearthy.groups.api;

import java.util.List;
import java.util.UUID;

/**
 * Eventos do módulo groups, publicados na mesma transação da mudança.
 * Carregam os destinatários para que notifications não precise consultar groups.internal.
 */
public final class GroupEvents {

	private GroupEvents() {
	}

	/** Pedido de entrada criado. Destinatários: administradores do grupo. */
	public record JoinRequested(UUID groupId, String groupName, UUID requestId, UUID requesterId,
			String requesterName, List<UUID> adminIds) {
	}

	/** Pedido aprovado. Destinatário: quem pediu. */
	public record JoinApproved(UUID groupId, String groupName, UUID userId) {
	}
}
