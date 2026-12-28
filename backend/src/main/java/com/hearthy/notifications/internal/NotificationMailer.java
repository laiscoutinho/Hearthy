package com.hearthy.notifications.internal;

import com.hearthy.identity.api.UserDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** E-mail de aviso em texto simples. Falha de envio é registrada e não desfaz a notificação. */
@Component
class NotificationMailer {

	private static final Logger LOG = LoggerFactory.getLogger(NotificationMailer.class);

	private final JavaMailSender mailSender;
	private final String from;
	private final String frontendUrl;

	NotificationMailer(JavaMailSender mailSender, @Value("${hearthy.mail.from}") String from,
			@Value("${hearthy.web.frontend-url}") String frontendUrl) {
		this.mailSender = mailSender;
		this.from = from;
		this.frontendUrl = frontendUrl;
	}

	void send(UserDirectory.Contact contact, String title, String body) {
		deliver(contact.email(), title, body + "\n\nVocê pode escolher quais avisos recebe em " + frontendUrl
				+ "/configuracoes");
	}

	/** Convite para quem pode não ter conta ainda. O texto leva o próprio link. */
	void sendInvite(String email, String title, String body) {
		deliver(email, title, body);
	}

	private void deliver(String to, String title, String text) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(to);
		message.setSubject("Hearthy: " + title);
		message.setText(text);
		try {
			mailSender.send(message);
		} catch (RuntimeException e) {
			LOG.warn("Falha ao enviar e-mail de aviso: {}", title, e);
		}
	}
}
