package com.hearthy.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

class ModuleBoundaryTest {

	static final List<String> MODULES = List.of("identity", "profile", "groups", "membership", "chat", "polls",
			"calendar", "letters", "wallet", "store", "gifts", "marketplace", "notifications", "moderation", "files",
			"analytics");

	private static final JavaClasses APPLICATION = new ClassFileImporter()
			.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
			.importPackages("com.hearthy");

	@ParameterizedTest
	@FieldSource("MODULES")
	void noModuleImportsAnotherModulesInternal(String module) {
		ModuleBoundaryRules.internalIsPrivate("com.hearthy", module).check(APPLICATION);
	}

	/** Evita que um nome errado na lista faça a regra passar sem verificar nada. */
	@ParameterizedTest
	@FieldSource("MODULES")
	void moduleHasApiAndInternalPackages(String module) {
		Path base = Path.of("src/main/java/com/hearthy", module);
		assertThat(Files.isDirectory(base.resolve("api"))).isTrue();
		assertThat(Files.isDirectory(base.resolve("internal"))).isTrue();
	}

	/** Prova que a regra realmente falha quando há uma violação. */
	@Test
	void ruleFailsOnViolation() {
		JavaClasses fixture = new ClassFileImporter().importPackages("com.hearthy.archfixture");
		assertThatThrownBy(() -> ModuleBoundaryRules.internalIsPrivate("com.hearthy.archfixture", "alpha").check(fixture))
				.isInstanceOf(AssertionError.class)
				.hasMessageContaining("BetaUsesAlphaInternal");
	}
}
