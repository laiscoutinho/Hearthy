package com.hearthy.groups.api;

import java.util.UUID;

/**
 * Eventos do módulo groups, publicados na mesma transação da mudança.
 * Carregam o que notifications precisa para não consultar groups.internal.
 */
public final class GroupEvents {

	private GroupEvents() {
	}

	/**
	 * Convite por e-mail criado. Destinatário: o e-mail convidado (fora do Hearthy, se não tiver conta).
	 * url leva ao convite; quem entra precisa estar logado com esse e-mail.
	 */
	public record EmailInvited(UUID groupId, String groupName, String inviterName, String email, String url) {
	}
}
