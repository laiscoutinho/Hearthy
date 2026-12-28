package com.hearthy.identity.internal.auth;

import java.time.Duration;
import org.springframework.web.util.HtmlUtils;

/**
 * Conteúdo dos e-mails de conta (confirmação e troca de senha), nas cores da marca: fundo escuro, gradiente
 * quente-frio (laranja, âmbar, azul-petróleo) e o código em destaque. Usa só estilos inline e nenhuma imagem
 * externa, para o e-mail abrir igual em qualquer cliente e não depender do site estar no ar.
 * O endereço das páginas vem da configuração do site, nunca do pedido.
 */
public final class AccountEmails {

	public static final String VERIFICATION_SUBJECT = "Seu código de confirmação do Hearthy";
	public static final String PASSWORD_RESET_SUBJECT = "Seu código para redefinir a senha do Hearthy";

	private static final String VERIFY_PATH = "/verificar-email";
	private static final String RESET_PATH = "/recuperar-senha";

	private AccountEmails() {
	}

	public static String verificationPlainText(String displayName, String code, Duration validity, String siteUrl) {
		return plainText(displayName, code, validity,
				"Seu código de confirmação do Hearthy é:",
				"Digite-o em " + page(siteUrl, VERIFY_PATH) + " para ativar sua conta. ",
				"Se você não criou uma conta, ignore este e-mail.");
	}

	public static String passwordResetPlainText(String displayName, String code, Duration validity, String siteUrl) {
		return plainText(displayName, code, validity,
				"Seu código para redefinir a senha do Hearthy é:",
				"Digite-o em " + page(siteUrl, RESET_PATH) + " para criar uma nova senha. ",
				"Se você não pediu a troca, ignore este e-mail: sua senha continua a mesma.");
	}

	public static String verificationHtml(String displayName, String code, Duration validity, String siteUrl) {
		String link = HtmlUtils.htmlEscape(page(siteUrl, VERIFY_PATH));
		return document(
				"Confirme seu e-mail",
				"<p style=\"margin:0 0 16px;\">Oi, " + HtmlUtils.htmlEscape(displayName) + ".</p>"
						+ "<p style=\"margin:0 0 20px;\">Digite este código em <a href=\"" + link + "\" style=\"color:#ffa15c;\">"
						+ link + "</a> para ativar sua conta:</p>",
				code,
				link,
				"Abrir o Hearthy e confirmar",
				"<p style=\"margin:0 0 12px;\">O código vale por " + minutes(validity) + ".</p>"
						+ "<p style=\"margin:0;\">Se você não criou uma conta, pode ignorar este e-mail com tranquilidade.</p>");
	}

	public static String passwordResetHtml(String displayName, String code, Duration validity, String siteUrl) {
		String link = HtmlUtils.htmlEscape(page(siteUrl, RESET_PATH));
		return document(
				"Redefina sua senha",
				"<p style=\"margin:0 0 16px;\">Oi, " + HtmlUtils.htmlEscape(displayName) + ".</p>"
						+ "<p style=\"margin:0 0 20px;\">Digite este código em <a href=\"" + link + "\" style=\"color:#ffa15c;\">"
						+ link + "</a> para criar uma nova senha:</p>",
				code,
				link,
				"Abrir o Hearthy e redefinir",
				"<p style=\"margin:0 0 12px;\">O código vale por " + minutes(validity) + ".</p>"
						+ "<p style=\"margin:0;\">Se você não pediu a troca, ignore este e-mail: sua senha continua a mesma.</p>");
	}

	private static String plainText(String displayName, String code, Duration validity,
			String intro, String instruction, String ignore) {
		return "Oi, " + displayName + ".\n\n"
				+ intro + "\n\n"
				+ "    " + code + "\n\n"
				+ instruction
				+ "O código vale por " + minutes(validity) + ". " + ignore + "\n\n"
				+ "Hearthy";
	}

	/** Layout comum: faixa de gradiente, título, texto, os seis dígitos, botão e rodapé. */
	private static String document(String heading, String intro, String code, String link, String buttonLabel,
			String outro) {
		StringBuilder digits = new StringBuilder();
		for (char digit : code.toCharArray()) {
			digits.append("<td style=\"width:44px;height:56px;text-align:center;background:#1a1714;"
					+ "border:1px solid #3a322b;border-radius:12px;font-family:Arial,Helvetica,sans-serif;"
					+ "font-size:28px;font-weight:700;color:#ffa15c;\">").append(digit).append("</td>")
					.append("<td style=\"width:8px;\"></td>");
		}
		return """
				<!DOCTYPE html>
				<html lang="pt-BR">
				<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
				<body style="margin:0;padding:0;background:#0b0b0b;">
				<table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#0b0b0b;padding:32px 12px;">
				<tr><td align="center">
				<table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:520px;background:#14110f;border-radius:20px;overflow:hidden;border:1px solid #2a231d;">
					<tr><td style="height:6px;background:#ff7a1a;background-image:linear-gradient(90deg,#ff7a1a 0%%,#ffb62e 40%%,#1d4f5c 100%%);font-size:0;line-height:0;">&nbsp;</td></tr>
					<tr><td style="padding:32px 36px 8px;font-family:Arial,Helvetica,sans-serif;">
						<p style="margin:0 0 6px;font-size:13px;letter-spacing:.14em;text-transform:uppercase;color:#8fd0dd;">Hearthy</p>
						<h1 style="margin:0;font-family:Georgia,'Times New Roman',serif;font-size:26px;line-height:1.2;color:#f4efe9;">%s</h1>
					</td></tr>
					<tr><td style="padding:12px 36px 0;font-family:Arial,Helvetica,sans-serif;font-size:16px;line-height:1.6;color:#c2b8ae;">
						%s
					</td></tr>
					<tr><td align="center" style="padding:0 36px;">
						<table role="presentation" cellpadding="0" cellspacing="0"><tr>%s</tr></table>
					</td></tr>
					<tr><td align="center" style="padding:24px 36px 0;">
						<a href="%s" style="display:inline-block;padding:12px 24px;border-radius:999px;background:#ff7a1a;color:#0b0b0b;font-family:Arial,Helvetica,sans-serif;font-size:15px;font-weight:700;text-decoration:none;">%s</a>
					</td></tr>
					<tr><td style="padding:24px 36px 8px;font-family:Arial,Helvetica,sans-serif;font-size:14px;line-height:1.6;color:#c2b8ae;">
						%s
					</td></tr>
					<tr><td style="padding:24px 36px 32px;border-top:1px solid #2a231d;font-family:Arial,Helvetica,sans-serif;font-size:12px;color:#8a8077;">
						Hearthy · desenvolvido com carinho
					</td></tr>
				</table>
				</td></tr>
				</table>
				</body>
				</html>
				""".formatted(heading, intro, digits, link, buttonLabel, outro);
	}

	/** Endereço de uma página do site, sem barra final duplicada. */
	private static String page(String siteUrl, String path) {
		return siteUrl.replaceAll("/+$", "") + path;
	}

	private static String minutes(Duration validity) {
		long minutes = validity.toMinutes();
		return minutes == 1 ? "1 minuto" : minutes + " minutos";
	}
}
