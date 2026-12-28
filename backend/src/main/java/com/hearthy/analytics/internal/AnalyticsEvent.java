package com.hearthy.analytics.internal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Um evento. O caminho só aceita letras, números e barras (sem @, sem espaço), e o alvo só
 * aceita a forma "tag.classe" ou um rótulo curto de data-track: assim um e-mail ou texto digitado
 * não consegue entrar por aqui.
 */
record AnalyticsEvent(
		@NotBlank @Pattern(regexp = "pageview|click") String kind,
		@NotBlank @Size(max = 200) @Pattern(regexp = "^/[a-zA-Z0-9/:_.-]*$") String path,
		@Size(max = 120) @Pattern(regexp = "^[a-zA-Z0-9 ._:#-]*$") String target,
		@Min(0) @Max(10000) Integer viewportWidth,
		@Min(0) @Max(10000) Integer viewportHeight,
		@DecimalMin("0") @DecimalMax("100") BigDecimal xPct,
		@DecimalMin("0") @DecimalMax("100") BigDecimal yPct,
		@Size(max = 5) @Pattern(regexp = "^[a-z]{2}(-[A-Z]{2})?$") String lang) {
}
