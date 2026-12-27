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
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(contact.email());
		message.setSubject("Hearthy: " + title);
		message.setText(body + "\n\nVocê pode escolher quais avisos recebe em " + frontendUrl + "/configuracoes");
		try {
			mailSender.send(message);
		} catch (RuntimeException e) {
			LOG.warn("Falha ao enviar aviso por e-mail para a conta {}", contact.id(), e);
		}
	}
}
