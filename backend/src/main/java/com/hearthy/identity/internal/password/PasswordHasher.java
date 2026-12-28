package com.hearthy.identity.internal.password;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;
import org.springframework.stereotype.Component;

/**
 * Senhas com Argon2id. Formato da string guardada: {@code $argon2id$v=19$m=...,t=...,p=...$sal$hash},
 * igual ao padrão PHC, para que os parâmetros possam subir sem invalidar senhas antigas.
 */
@Component
public class PasswordHasher {

	public static final int MEMORY_KIB = 19456;
	public static final int ITERATIONS = 2;
	public static final int PARALLELISM = 1;
	private static final int SALT_BYTES = 16;
	private static final int HASH_BYTES = 32;
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final Base64.Encoder ENCODER = Base64.getEncoder().withoutPadding();
	private static final Base64.Decoder DECODER = Base64.getDecoder();

	public String hash(String password) {
		byte[] salt = new byte[SALT_BYTES];
		RANDOM.nextBytes(salt);
		byte[] hash = derive(password, salt, MEMORY_KIB, ITERATIONS, PARALLELISM, HASH_BYTES);
		return "$argon2id$v=19$m=" + MEMORY_KIB + ",t=" + ITERATIONS + ",p=" + PARALLELISM
				+ "$" + ENCODER.encodeToString(salt) + "$" + ENCODER.encodeToString(hash);
	}

	public boolean matches(String password, String encoded) {
		String[] parts = encoded.split("\\$");
		if (parts.length != 6 || !"argon2id".equals(parts[1])) {
			return false;
		}
		int memory = 0;
		int iterations = 0;
		int parallelism = 0;
		for (String param : parts[3].split(",")) {
			String[] kv = param.split("=");
			int value = Integer.parseInt(kv[1]);
			switch (kv[0]) {
				case "m" -> memory = value;
				case "t" -> iterations = value;
				case "p" -> parallelism = value;
				default -> {
					return false;
				}
			}
		}
		byte[] salt = DECODER.decode(parts[4]);
		byte[] expected = DECODER.decode(parts[5]);
		byte[] actual = derive(password, salt, memory, iterations, parallelism, expected.length);
		return MessageDigest.isEqual(expected, actual);
	}

	private static byte[] derive(String password, byte[] salt, int memory, int iterations, int parallelism, int length) {
		Argon2Parameters params = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
				.withVersion(Argon2Parameters.ARGON2_VERSION_13)
				.withMemoryAsKB(memory)
				.withIterations(iterations)
				.withParallelism(parallelism)
				.withSalt(salt)
				.build();
		Argon2BytesGenerator generator = new Argon2BytesGenerator();
		generator.init(params);
		byte[] out = new byte[length];
		generator.generateBytes(password.getBytes(StandardCharsets.UTF_8), out);
		return out;
	}
}
