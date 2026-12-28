package com.hearthy.identity.internal.email;

import java.time.Duration;

/** Envio de e-mails de conta. A implementação real usa SMTP (Mailpit em local). */
public interface EmailSender {

	public void sendEmailVerification(String to, String displayName, String code, Duration validity);

	public void sendPasswordReset(String to, String displayName, String code, Duration validity);
}
