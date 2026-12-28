package com.hearthy.identity.internal.password;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Regras de senha para cadastro e troca de senha. O login não usa esta classe: contas antigas continuam entrando.
 *
 * <p>Regras: mínimo de 6 caracteres; pelo menos uma letra, um número e um caractere especial; sem sequência
 * de três caracteres crescente ou decrescente (123, 321, abc, cba), só entre números ou só entre letras.
 * O mesmo conjunto de regras existe no frontend, em {@code core/password/password-rules.ts}; mudar um, muda o outro.
 */
public final class PasswordPolicy {

	public static final int MIN_LENGTH = 6;

	/** Chaves das regras não cumpridas, na ordem da tela. Vazio quando a senha é aceita. */
	public enum Rule { LENGTH, LETTER, DIGIT, SPECIAL, SEQUENCE }

	private PasswordPolicy() {
	}

	public static List<Rule> unmetRules(String password) {
		List<Rule> unmet = new ArrayList<>();
		if (password == null || password.codePointCount(0, password.length()) < MIN_LENGTH) {
			unmet.add(Rule.LENGTH);
		}
		if (password == null || password.chars().noneMatch(Character::isLetter)) {
			unmet.add(Rule.LETTER);
		}
		if (password == null || password.chars().noneMatch(Character::isDigit)) {
			unmet.add(Rule.DIGIT);
		}
		if (password == null || password.chars().noneMatch(ch -> !Character.isLetterOrDigit(ch) && !Character.isWhitespace(ch))) {
			unmet.add(Rule.SPECIAL);
		}
		if (password != null && hasSequence(password)) {
			unmet.add(Rule.SEQUENCE);
		}
		return unmet;
	}

	public static boolean accepts(String password) {
		return unmetRules(password).isEmpty();
	}

	/** Três caracteres seguidos, em ordem, ambos números ou ambos letras (sem diferenciar maiúscula). */
	public static boolean hasSequence(String password) {
		String s = password.toLowerCase(Locale.ROOT);
		for (int i = 0; i + 2 < s.length(); i++) {
			char a = s.charAt(i);
			char b = s.charAt(i + 1);
			char c = s.charAt(i + 2);
			if (sameKind(a, b, c) && (step(a, b) == 1 && step(b, c) == 1 || step(a, b) == -1 && step(b, c) == -1)) {
				return true;
			}
		}
		return false;
	}

	private static boolean sameKind(char a, char b, char c) {
		return Character.isDigit(a) && Character.isDigit(b) && Character.isDigit(c)
				|| Character.isLetter(a) && Character.isLetter(b) && Character.isLetter(c);
	}

	private static int step(char from, char to) {
		return to - from;
	}
}
