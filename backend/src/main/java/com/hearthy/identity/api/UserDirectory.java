package com.hearthy.identity.api;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Consulta de dados básicos de pessoas para outros módulos. Não expõe hashes nem sessões. */
public interface UserDirectory {

	record Contact(UUID id, String email, String displayName) {
	}

	Map<UUID, String> displayNames(Collection<UUID> userIds);

	Optional<Contact> contact(UUID userId);
}
