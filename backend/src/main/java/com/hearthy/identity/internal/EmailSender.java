package com.hearthy.identity.internal;

import java.time.Duration;

/** Envio de e-mails de conta. A implementação real usa SMTP (Mailpit em local). */
interface EmailSender {

	void sendEmailVerification(String to, String displayName, String code, Duration validity);

	void sendPasswordReset(String to, String displayName, String code, Duration validity);
}
