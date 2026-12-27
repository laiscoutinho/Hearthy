package com.hearthy.identity.internal;

import com.hearthy.identity.api.UserDirectory;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
class UserDirectoryImpl implements UserDirectory {

	private final JdbcClient jdbc;

	UserDirectoryImpl(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public Map<UUID, String> displayNames(Collection<UUID> userIds) {
		Map<UUID, String> names = new HashMap<>();
		if (userIds.isEmpty()) {
			return names;
		}
		jdbc.sql("SELECT id, display_name FROM users WHERE id IN (:ids)")
				.param("ids", userIds)
				.query((rs, n) -> names.put(rs.getObject("id", UUID.class), rs.getString("display_name")))
				.list();
		return names;
	}

	@Override
	public Optional<Contact> contact(UUID userId) {
		return jdbc.sql("SELECT id, email, display_name FROM users WHERE id = :id")
				.param("id", userId)
				.query((rs, n) -> new Contact(rs.getObject("id", UUID.class),
						rs.getString("email"), rs.getString("display_name")))
				.optional();
	}
}
