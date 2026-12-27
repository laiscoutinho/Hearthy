package com.hearthy.support;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
@AutoConfigureMockMvc
@Import(PostgresContainerConfig.class)
public abstract class IntegrationTest {

	private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");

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
		jdbc.sql("""
				TRUNCATE users, sessions, email_tokens, groups, group_memberships, group_invites,
				         group_join_requests, notifications, notification_preferences CASCADE
				""").update();
		rateLimiter.clear();
	}

	/** Cria a conta, confirma o e-mail pelo link recebido, entra e devolve o cliente autenticado. */
	protected ApiClient verifiedClient(String email, String displayName) throws Exception {
		ApiClient client = newClient();
		client.post("/v1/auth/signup", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD
				+ "\",\"displayName\":\"" + displayName + "\"}");
		String token = tokenFrom(lastMail());
		client.post("/v1/auth/verify-email", "{\"token\":\"" + token + "\"}");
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

	protected void assertMailCount(int expected) {
		verify(mailSender, times(expected)).send(org.mockito.ArgumentMatchers.<SimpleMailMessage>any());
	}

	protected static String tokenFrom(SimpleMailMessage mail) {
		Matcher matcher = TOKEN.matcher(mail.getText());
		if (!matcher.find()) {
			throw new AssertionError("E-mail sem token: " + mail.getText());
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
