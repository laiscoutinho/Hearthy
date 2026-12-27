package com.hearthy.identity.internal;

/** Envio de e-mails de conta. A implementação real usa SMTP (Mailpit em local). */
interface EmailSender {

	void sendEmailVerification(String to, String displayName, String verificationUrl);
}
