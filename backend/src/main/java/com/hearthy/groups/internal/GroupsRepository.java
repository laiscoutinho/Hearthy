package com.hearthy.groups.internal;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Consultas do módulo groups. Todas parametrizadas. Grupo excluído (deleted_at) some de todas elas. */
@Repository
class GroupsRepository {

	record GroupRow(UUID id, String name, String description, String kind, UUID createdBy,
			boolean membersCanInvite, Integer inviteTtlHours, boolean calendarEnabled, Instant createdAt,
			String myRole, int memberCount) {
	}

	record MembershipRow(UUID userId, String role, Instant joinedAt) {
	}

	record InviteRow(UUID id, UUID groupId, String token, UUID createdBy, Instant createdAt, Instant expiresAt,
			Instant revokedAt, String groupName, String kind) {
	}

	record JoinRequestRow(UUID id, UUID groupId, UUID userId, String status, Instant createdAt) {
	}

	private static final String GROUP_COLUMNS = """
			g.id, g.name, g.description, g.kind, g.created_by, g.members_can_invite, g.invite_ttl_hours,
			g.calendar_enabled, g.created_at,
			(SELECT count(*) FROM group_memberships c WHERE c.group_id = g.id) AS member_count
			""";

	private final JdbcClient jdbc;

	GroupsRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	/** Trava a linha da pessoa para serializar limites de plano (criar grupo, aprovar entrada). */
	void lockUser(UUID userId) {
		jdbc.sql("SELECT id FROM users WHERE id = :id FOR UPDATE").param("id", userId).query().singleRow();
	}

	int countCreatedGroups(UUID userId) {
		return jdbc.sql("SELECT count(*) FROM groups WHERE created_by = :id AND deleted_at IS NULL")
				.param("id", userId).query(Integer.class).single();
	}

	int countMemberships(UUID userId) {
		return jdbc.sql("""
				SELECT count(*) FROM group_memberships m JOIN groups g ON g.id = m.group_id
				WHERE m.user_id = :id AND g.deleted_at IS NULL
				""")
				.param("id", userId).query(Integer.class).single();
	}

	void insertGroup(UUID id, String name, String description, String kind, UUID createdBy, Instant now) {
		jdbc.sql("""
				INSERT INTO groups (id, name, description, kind, created_by, created_at, updated_at)
				VALUES (:id, :name, :description, :kind, :createdBy, :now, :now)
				""")
				.param("id", id).param("name", name).param("description", description)
				.param("kind", kind).param("createdBy", createdBy).param("now", ts(now))
				.update();
	}

	void insertMembership(UUID groupId, UUID userId, String role, Instant now) {
		jdbc.sql("""
				INSERT INTO group_memberships (group_id, user_id, role, joined_at)
				VALUES (:groupId, :userId, :role, :now)
				""")
				.param("groupId", groupId).param("userId", userId).param("role", role).param("now", ts(now))
				.update();
	}

	Optional<GroupRow> findGroup(UUID groupId, UUID viewerId) {
		return jdbc.sql("""
				SELECT %s, m.role AS my_role
				FROM groups g JOIN group_memberships m ON m.group_id = g.id AND m.user_id = :viewer
				WHERE g.id = :groupId AND g.deleted_at IS NULL
				""".formatted(GROUP_COLUMNS))
				.param("groupId", groupId).param("viewer", viewerId)
				.query(GroupsRepository::groupRow).optional();
	}

	/** Grupos em que a pessoa participa, do mais novo para o mais antigo. */
	List<GroupRow> listGroups(UUID viewerId, Instant cursorAt, UUID cursorId, int limit) {
		return jdbc.sql("""
				SELECT %s, m.role AS my_role
				FROM group_memberships m JOIN groups g ON g.id = m.group_id
				WHERE m.user_id = :viewer AND g.deleted_at IS NULL
				  AND (CAST(:cursorAt AS timestamptz) IS NULL
				       OR (g.created_at, g.id) < (CAST(:cursorAt AS timestamptz), CAST(:cursorId AS uuid)))
				ORDER BY g.created_at DESC, g.id DESC
				LIMIT :limit
				""".formatted(GROUP_COLUMNS))
				.param("viewer", viewerId)
				.param("cursorAt", cursorAt == null ? null : ts(cursorAt))
				.param("cursorId", cursorId)
				.param("limit", limit)
				.query(GroupsRepository::groupRow).list();
	}

	void updateGroup(UUID groupId, String name, String description, Instant now) {
		jdbc.sql("UPDATE groups SET name = :name, description = :description, updated_at = :now WHERE id = :id")
				.param("id", groupId).param("name", name).param("description", description).param("now", ts(now))
				.update();
	}

	void updateSettings(UUID groupId, boolean membersCanInvite, Integer inviteTtlHours, Instant now) {
		jdbc.sql("""
				UPDATE groups SET members_can_invite = :canInvite, invite_ttl_hours = :ttl, updated_at = :now
				WHERE id = :id
				""")
				.param("id", groupId).param("canInvite", membersCanInvite).param("ttl", inviteTtlHours)
				.param("now", ts(now)).update();
	}

	void softDeleteGroup(UUID groupId, Instant now) {
		jdbc.sql("UPDATE groups SET deleted_at = :now, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
				.param("id", groupId).param("now", ts(now)).update();
	}

	Optional<String> roleOf(UUID groupId, UUID userId) {
		return jdbc.sql("""
				SELECT m.role FROM group_memberships m JOIN groups g ON g.id = m.group_id
				WHERE m.group_id = :groupId AND m.user_id = :userId AND g.deleted_at IS NULL
				""")
				.param("groupId", groupId).param("userId", userId).query(String.class).optional();
	}

	boolean isMember(UUID groupId, UUID userId) {
		return roleOf(groupId, userId).isPresent();
	}

	int memberCount(UUID groupId) {
		return jdbc.sql("SELECT count(*) FROM group_memberships WHERE group_id = :groupId")
				.param("groupId", groupId).query(Integer.class).single();
	}

	List<MembershipRow> members(UUID groupId) {
		return jdbc.sql("""
				SELECT user_id, role, joined_at FROM group_memberships
				WHERE group_id = :groupId ORDER BY joined_at, user_id
				""")
				.param("groupId", groupId).query((rs, n) -> new MembershipRow(
						rs.getObject("user_id", UUID.class), rs.getString("role"), instant(rs, "joined_at")))
				.list();
	}

	List<UUID> adminIds(UUID groupId) {
		return jdbc.sql("SELECT user_id FROM group_memberships WHERE group_id = :groupId AND role = 'ADMIN'")
				.param("groupId", groupId).query(UUID.class).list();
	}

	int adminCount(UUID groupId) {
		return jdbc.sql("SELECT count(*) FROM group_memberships WHERE group_id = :groupId AND role = 'ADMIN'")
				.param("groupId", groupId).query(Integer.class).single();
	}

	Optional<UUID> oldestOtherMember(UUID groupId, UUID exceptUserId) {
		return jdbc.sql("""
				SELECT user_id FROM group_memberships WHERE group_id = :groupId AND user_id <> :except
				ORDER BY joined_at, user_id LIMIT 1
				""")
				.param("groupId", groupId).param("except", exceptUserId).query(UUID.class).optional();
	}

	void setRole(UUID groupId, UUID userId, String role) {
		jdbc.sql("UPDATE group_memberships SET role = :role WHERE group_id = :groupId AND user_id = :userId")
				.param("role", role).param("groupId", groupId).param("userId", userId).update();
	}

	void deleteMembership(UUID groupId, UUID userId) {
		jdbc.sql("DELETE FROM group_memberships WHERE group_id = :groupId AND user_id = :userId")
				.param("groupId", groupId).param("userId", userId).update();
	}

	void insertInvite(UUID id, UUID groupId, String token, UUID createdBy, Instant now, Instant expiresAt) {
		jdbc.sql("""
				INSERT INTO group_invites (id, group_id, token, created_by, created_at, expires_at)
				VALUES (:id, :groupId, :token, :createdBy, :now, :expiresAt)
				""")
				.param("id", id).param("groupId", groupId).param("token", token).param("createdBy", createdBy)
				.param("now", ts(now)).param("expiresAt", expiresAt == null ? null : ts(expiresAt))
				.update();
	}

	/** Convites ativos (não revogados) do grupo, do mais novo para o mais antigo. */
	List<InviteRow> activeInvites(UUID groupId) {
		return jdbc.sql("""
				SELECT i.id, i.group_id, i.token, i.created_by, i.created_at, i.expires_at, i.revoked_at,
				       g.name AS group_name, g.kind
				FROM group_invites i JOIN groups g ON g.id = i.group_id
				WHERE i.group_id = :groupId AND i.revoked_at IS NULL AND g.deleted_at IS NULL
				ORDER BY i.created_at DESC, i.id DESC
				""")
				.param("groupId", groupId).query(GroupsRepository::inviteRow).list();
	}

	Optional<InviteRow> findInviteByToken(String token) {
		return jdbc.sql("""
				SELECT i.id, i.group_id, i.token, i.created_by, i.created_at, i.expires_at, i.revoked_at,
				       g.name AS group_name, g.kind
				FROM group_invites i JOIN groups g ON g.id = i.group_id
				WHERE i.token = :token AND g.deleted_at IS NULL
				""")
				.param("token", token)
				.query(GroupsRepository::inviteRow)
				.optional();
	}

	/** Revoga o convite. Devolve false se não existe no grupo ou já estava revogado. */
	boolean revokeInvite(UUID groupId, UUID inviteId, Instant now) {
		return jdbc.sql("""
				UPDATE group_invites SET revoked_at = :now
				WHERE id = :inviteId AND group_id = :groupId AND revoked_at IS NULL
				""")
				.param("now", ts(now)).param("inviteId", inviteId).param("groupId", groupId)
				.update() == 1;
	}

	void insertJoinRequest(UUID id, UUID groupId, UUID userId, UUID inviteId, Instant now) {
		jdbc.sql("""
				INSERT INTO group_join_requests (id, group_id, user_id, invite_id, status, created_at)
				VALUES (:id, :groupId, :userId, :inviteId, 'PENDING', :now)
				""")
				.param("id", id).param("groupId", groupId).param("userId", userId)
				.param("inviteId", inviteId).param("now", ts(now)).update();
	}

	List<JoinRequestRow> pendingRequests(UUID groupId) {
		return jdbc.sql("""
				SELECT id, group_id, user_id, status, created_at FROM group_join_requests
				WHERE group_id = :groupId AND status = 'PENDING'
				ORDER BY created_at, id
				""")
				.param("groupId", groupId).query(GroupsRepository::requestRow).list();
	}

	Optional<JoinRequestRow> findRequest(UUID groupId, UUID requestId) {
		return jdbc.sql("""
				SELECT id, group_id, user_id, status, created_at FROM group_join_requests
				WHERE id = :id AND group_id = :groupId
				""")
				.param("id", requestId).param("groupId", groupId).query(GroupsRepository::requestRow).optional();
	}

	/** Passa o pedido de PENDING para o status final. Devolve false se já não estava pendente. */
	boolean decideRequest(UUID requestId, String status, UUID decidedBy, Instant now) {
		return jdbc.sql("""
				UPDATE group_join_requests SET status = :status, decided_at = :now, decided_by = :by
				WHERE id = :id AND status = 'PENDING'
				""")
				.param("status", status).param("now", ts(now)).param("by", decidedBy).param("id", requestId)
				.update() == 1;
	}

	private static GroupRow groupRow(ResultSet rs, int n) throws SQLException {
		return new GroupRow(
				rs.getObject("id", UUID.class),
				rs.getString("name"),
				rs.getString("description"),
				rs.getString("kind"),
				rs.getObject("created_by", UUID.class),
				rs.getBoolean("members_can_invite"),
				rs.getObject("invite_ttl_hours") == null ? null : rs.getInt("invite_ttl_hours"),
				rs.getBoolean("calendar_enabled"),
				instant(rs, "created_at"),
				rs.getString("my_role"),
				rs.getInt("member_count"));
	}

	private static InviteRow inviteRow(ResultSet rs, int n) throws SQLException {
		return new InviteRow(
				rs.getObject("id", UUID.class),
				rs.getObject("group_id", UUID.class),
				rs.getString("token"),
				rs.getObject("created_by", UUID.class),
				instant(rs, "created_at"),
				instant(rs, "expires_at"),
				instant(rs, "revoked_at"),
				rs.getString("group_name"),
				rs.getString("kind"));
	}

	private static JoinRequestRow requestRow(ResultSet rs, int n) throws SQLException {
		return new JoinRequestRow(
				rs.getObject("id", UUID.class),
				rs.getObject("group_id", UUID.class),
				rs.getObject("user_id", UUID.class),
				rs.getString("status"),
				instant(rs, "created_at"));
	}

	private static Instant instant(ResultSet rs, String column) throws SQLException {
		OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
		return value == null ? null : value.toInstant();
	}

	private static OffsetDateTime ts(Instant instant) {
		return instant.atOffset(ZoneOffset.UTC);
	}
}
