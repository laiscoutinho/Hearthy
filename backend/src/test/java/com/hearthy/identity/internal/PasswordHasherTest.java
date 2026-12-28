package com.hearthy.identity.internal;

import com.hearthy.identity.internal.password.PasswordHasher;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

	private final PasswordHasher hasher = new PasswordHasher();

	@Test
	void hashUsesArgon2idPhcFormat() {
		String encoded = hasher.hash("senha-bem-longa-1");

		assertThat(encoded).startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
		assertThat(encoded).doesNotContain("senha-bem-longa-1");
	}

	@Test
	void acceptsTheRightPasswordOnly() {
		String encoded = hasher.hash("senha-bem-longa-1");

		assertThat(hasher.matches("senha-bem-longa-1", encoded)).isTrue();
		assertThat(hasher.matches("senha-bem-longa-2", encoded)).isFalse();
	}

	@Test
	void saltMakesEqualPasswordsHashDifferently() {
		assertThat(hasher.hash("mesma-senha-123")).isNotEqualTo(hasher.hash("mesma-senha-123"));
	}

	@Test
	void rejectsUnknownFormat() {
		assertThat(hasher.matches("qualquer-senha", "texto-qualquer")).isFalse();
	}
}
