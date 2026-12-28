package com.hearthy.groups.internal.invites;

import java.security.SecureRandom;
import java.util.Base64;

/** Token de convite: 256 bits aleatórios em base64 URL-safe. */
public final class InviteTokens {

	private static final SecureRandom RANDOM = new SecureRandom();

	private InviteTokens() {
	}

	public static String generate() {
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}
