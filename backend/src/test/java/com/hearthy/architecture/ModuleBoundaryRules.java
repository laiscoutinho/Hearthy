package com.hearthy.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.lang.ArchRule;

final class ModuleBoundaryRules {

	private ModuleBoundaryRules() {
	}

	/** Só o próprio módulo pode depender do seu pacote internal. */
	static ArchRule internalIsPrivate(String rootPackage, String module) {
		String modulePackage = rootPackage + "." + module;
		return noClasses()
				.that().resideOutsideOfPackage(modulePackage + "..")
				.should().dependOnClassesThat().resideInAPackage(modulePackage + ".internal..")
				// os módulos ainda estão vazios
				.allowEmptyShould(true);
	}
}
