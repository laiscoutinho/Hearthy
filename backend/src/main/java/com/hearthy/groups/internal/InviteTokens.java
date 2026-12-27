package com.hearthy.groups.internal;

import java.security.SecureRandom;
import java.util.Base64;

/** Token de convite: 256 bits aleatórios em base64 URL-safe. */
final class InviteTokens {

	private static final SecureRandom RANDOM = new SecureRandom();

	private InviteTokens() {
	}

	static String generate() {
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}
