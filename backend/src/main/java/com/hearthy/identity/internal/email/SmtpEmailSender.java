package com.hearthy.identity.internal.email;

import com.hearthy.identity.internal.auth.AccountEmails;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class SmtpEmailSender implements EmailSender {

	private final JavaMailSender mailSender;
	private final String from;
	private final String siteUrl;

	public SmtpEmailSender(JavaMailSender mailSender, @Value("${hearthy.mail.from}") String from,
			@Value("${hearthy.web.frontend-url}") String siteUrl) {
		this.mailSender = mailSender;
		this.from = from;
		this.siteUrl = siteUrl;
	}

	@Override
	public void sendEmailVerification(String to, String displayName, String code, Duration validity) {
		send(to, AccountEmails.VERIFICATION_SUBJECT,
				AccountEmails.verificationPlainText(displayName, code, validity, siteUrl),
				AccountEmails.verificationHtml(displayName, code, validity, siteUrl));
	}

	@Override
	public void sendPasswordReset(String to, String displayName, String code, Duration validity) {
		send(to, AccountEmails.PASSWORD_RESET_SUBJECT,
				AccountEmails.passwordResetPlainText(displayName, code, validity, siteUrl),
				AccountEmails.passwordResetHtml(displayName, code, validity, siteUrl));
	}

	private void send(String to, String subject, String plain, String html) {
		MimeMessage message = mailSender.createMimeMessage();
		try {
			MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
			helper.setFrom(from);
			helper.setTo(to);
			helper.setSubject(subject);
			helper.setText(plain, html);
		} catch (MessagingException error) {
			throw new MailPreparationException("Não foi possível montar o e-mail: " + subject, error);
		}
		mailSender.send(message);
	}
}
