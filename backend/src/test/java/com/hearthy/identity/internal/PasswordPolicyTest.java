package com.hearthy.identity.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.hearthy.identity.internal.password.PasswordPolicy;
import com.hearthy.identity.internal.password.PasswordPolicy.Rule;
import org.junit.jupiter.api.Test;

class PasswordPolicyTest {

	@Test
	void acceptsASixCharacterPasswordWithLetterDigitAndSpecial() {
		assertThat(PasswordPolicy.unmetRules("a1!b2c")).isEmpty();
		assertThat(PasswordPolicy.accepts("senha-bem-longa-1")).isTrue();
	}

	@Test
	void rejectsShorterThanSix() {
		assertThat(PasswordPolicy.unmetRules("a1!b2")).containsExactly(Rule.LENGTH);
	}

	@Test
	void reportsEachMissingKindSeparately() {
		assertThat(PasswordPolicy.unmetRules("abcdef")).containsExactly(Rule.DIGIT, Rule.SPECIAL, Rule.SEQUENCE);
		assertThat(PasswordPolicy.unmetRules("ab1!x9")).isEmpty();
		assertThat(PasswordPolicy.unmetRules("qwe!r7")).isEmpty();
		assertThat(PasswordPolicy.unmetRules("12345!")).containsExactly(Rule.LETTER, Rule.SEQUENCE);
		assertThat(PasswordPolicy.unmetRules("ab 9x7")).containsExactly(Rule.SPECIAL);
	}

	@Test
	void rejectsAscendingAndDescendingSequencesOfDigitsAndLetters() {
		assertThat(PasswordPolicy.hasSequence("a1!123")).isTrue();
		assertThat(PasswordPolicy.hasSequence("x!321z")).isTrue();
		assertThat(PasswordPolicy.hasSequence("ab!ABC")).isTrue();
		assertThat(PasswordPolicy.hasSequence("cba1!x")).isTrue();
	}

	@Test
	void letsNonSequentialMixturesThrough() {
		assertThat(PasswordPolicy.hasSequence("a1!b2c")).isFalse();
		assertThat(PasswordPolicy.hasSequence("ab!1-9")).isFalse();
		// Dígito seguido de letra não conta como sequência.
		assertThat(PasswordPolicy.hasSequence("9a!bc")).isFalse();
	}

	@Test
	void nullIsRejectedWithEveryRule() {
		assertThat(PasswordPolicy.unmetRules(null))
				.containsExactly(Rule.LENGTH, Rule.LETTER, Rule.DIGIT, Rule.SPECIAL);
	}
}
