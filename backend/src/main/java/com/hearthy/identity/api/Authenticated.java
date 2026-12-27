package com.hearthy.identity.api;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca um parâmetro {@link AuthenticatedUser}. Sem sessão válida responde 401 UNAUTHENTICATED;
 * com e-mail não verificado responde 403 EMAIL_NOT_VERIFIED.
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface Authenticated {
}
