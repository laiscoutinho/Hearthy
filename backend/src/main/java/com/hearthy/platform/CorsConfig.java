package com.hearthy.platform;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Libera o navegador a chamar a API a partir das origens de {@code hearthy.web.allowed-origins}.
 * Com credenciais (cookies de sessão), a origem precisa ser explícita: nunca {@code *}.
 */
@Configuration
class CorsConfig implements WebMvcConfigurer {

	private final String[] allowedOrigins;

	CorsConfig(@Value("${hearthy.web.allowed-origins}") List<String> allowedOrigins) {
		this.allowedOrigins = allowedOrigins.toArray(String[]::new);
	}

	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/v1/**")
				.allowedOrigins(allowedOrigins)
				.allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE")
				.allowedHeaders("Content-Type", Cookies.CSRF_HEADER)
				.allowCredentials(true)
				.maxAge(3600);
	}
}
