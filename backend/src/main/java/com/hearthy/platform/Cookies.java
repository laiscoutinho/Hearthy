package com.hearthy.platform;

/** Nomes dos cookies de sessão. Mudar aqui muda em todo o backend. */
public final class Cookies {

	/** Token de acesso curto. HttpOnly. */
	public static final String SESSION = "hearthy_session";
	/** Refresh token, enviado só para /v1/auth. HttpOnly. */
	public static final String REFRESH = "hearthy_refresh";
	/** Token de CSRF, legível pelo JavaScript para ser copiado no cabeçalho X-CSRF-Token. */
	public static final String CSRF = "hearthy_csrf";
	/** Cabeçalho que carrega o token de CSRF. */
	public static final String CSRF_HEADER = "X-CSRF-Token";

	private Cookies() {
	}
}
