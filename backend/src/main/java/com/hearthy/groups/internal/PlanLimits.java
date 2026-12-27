package com.hearthy.groups.internal;

/**
 * Limites de grupos por plano. Enquanto não existe assinatura (módulo membership), todos usam o plano Grátis.
 * Valores de docs/regras-de-negocio.md: Grátis 2 criados / 5 no total; Chama 8/15; Fogueira 20/30.
 */
import java.util.UUID;

record PlanLimits(int createdGroups, int totalGroups) {

	static final PlanLimits GRATIS = new PlanLimits(2, 5);

	static PlanLimits forUser(UUID userId) {
		return GRATIS;
	}
}
