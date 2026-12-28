package com.hearthy.groups.internal;

/**
 * Limites de grupos por plano. O plano de cada conta fica em users.plan_key (V12).
 * Valores de docs/regras-de-negocio.md: Grátis 2 criados / 5 no total; Chama 8/15; Fogueira 20/30.
 */
public record PlanLimits(String key, int createdGroups, int totalGroups) {

	public static final PlanLimits GRATIS = new PlanLimits("GRATIS", 2, 5);
	public static final PlanLimits CHAMA = new PlanLimits("CHAMA", 8, 15);
	public static final PlanLimits FOGUEIRA = new PlanLimits("FOGUEIRA", 20, 30);

	/** Plano desconhecido cai no Grátis, para nunca liberar limite por dado inesperado. */
	public static PlanLimits of(String planKey) {
		return switch (planKey == null ? "" : planKey) {
			case "CHAMA" -> CHAMA;
			case "FOGUEIRA" -> FOGUEIRA;
			default -> GRATIS;
		};
	}
}
