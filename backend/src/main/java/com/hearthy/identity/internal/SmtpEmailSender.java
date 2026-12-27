package com.hearthy.identity.internal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
class SmtpEmailSender implements EmailSender {

	private final JavaMailSender mailSender;
	private final String from;

	SmtpEmailSender(JavaMailSender mailSender, @Value("${hearthy.mail.from}") String from) {
		this.mailSender = mailSender;
		this.from = from;
	}

	@Override
	public void sendEmailVerification(String to, String displayName, String verificationUrl) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(to);
		message.setSubject("Confirme seu e-mail no Hearthy");
		message.setText("Oi, " + displayName + ".\n\n"
				+ "Para ativar sua conta, abra este link:\n" + verificationUrl + "\n\n"
				+ "O link vale por 24 horas. Se você não criou uma conta, ignore este e-mail.");
		mailSender.send(message);
	}
}
