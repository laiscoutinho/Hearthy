package com.hearthy.support;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import com.hearthy.platform.RateLimiter;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Base dos testes de integração: aplicação completa, PostgreSQL real em Docker e e-mail
 * capturado no lugar do SMTP. Cada teste começa com o banco vazio.
 */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(PostgresContainerConfig.class)
public abstract class IntegrationTest {

	private static final Pattern CODE = Pattern.compile("(?m)^    (\\d{6})$");

	@Autowired
	protected MockMvc mvc;

	@Autowired
	protected JdbcClient jdbc;

	@Autowired
	protected RateLimiter rateLimiter;

	@MockitoBean
	protected JavaMailSender mailSender;

	/** Senha usada por todas as contas criadas pelos helpers. */
	protected static final String PASSWORD = "senha-bem-longa-1";

	@BeforeEach
	void cleanDatabase() {
		when(mailSender.createMimeMessage()).thenAnswer(call -> new MimeMessage(Session.getInstance(new Properties())));
		jdbc.sql("""
				TRUNCATE users, sessions, email_tokens, groups, group_memberships, group_invites,
				         notifications, notification_preferences, analytics_events CASCADE
				""").update();
		rateLimiter.clear();
	}

	/** Cria a conta, confirma o e-mail pelo link recebido, entra e devolve o cliente autenticado. */
	protected ApiClient verifiedClient(String email, String displayName) throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD
				+ "\",\"displayName\":\"" + displayName + "\",\"acceptTerms\":true}");
		String code = codeFrom(lastVerificationMail());
		client.post("/v1/auth/verify-email", "{\"email\":\"" + email + "\",\"code\":\"" + code + "\"}");
		client.post("/v1/auth/login", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
		return client;
	}

	protected String userId(String email) {
		return jdbc.sql("SELECT id::text FROM users WHERE email = :email")
				.param("email", email).query(String.class).single();
	}

	/** Último e-mail enviado pelo sistema. */
	protected SimpleMailMessage lastMail() {
		ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender, atLeastOnce()).send(captor.capture());
		return captor.getValue();
	}

	/** Último e-mail de confirmação (HTML + texto). */
	protected MimeMessage lastVerificationMail() {
		ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
		verify(mailSender, atLeastOnce()).send(captor.capture());
		return captor.getValue();
	}

	/** Conta os e-mails de confirmação enviados (MimeMessage). */
	protected void assertMailCount(int expected) {
		verify(mailSender, times(expected)).send(org.mockito.ArgumentMatchers.<MimeMessage>any());
	}

	/** Texto puro do e-mail de confirmação. O helper envolve o alternative em um mixed, então desce até o text/plain. */
	protected static String plainTextOf(MimeMessage mail) throws Exception {
		return firstTextPlain(mail.getContent());
	}

	private static String firstTextPlain(Object content) throws Exception {
		if (content instanceof Multipart multipart) {
			for (int i = 0; i < multipart.getCount(); i++) {
				String found = firstTextPlain(multipart.getBodyPart(i).getContent());
				if (found != null) {
					return found;
				}
			}
			return null;
		}
		if (content instanceof String text) {
			return text;
		}
		return null;
	}

	/** Código de 6 dígitos do e-mail de confirmação. */
	protected static String codeFrom(MimeMessage mail) throws Exception {
		Matcher matcher = CODE.matcher(plainTextOf(mail));
		if (!matcher.find()) {
			throw new AssertionError("E-mail sem código: " + plainTextOf(mail));
		}
		return matcher.group(1);
	}

	/** Cliente novo, após a primeira visita, como um navegador que acabou de abrir o site. */
	protected ApiClient newClient() throws Exception {
		ApiClient client = new ApiClient(mvc);
		client.get("/v1/health");
		return client;
	}
}
