package com.hearthy.groups.internal;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Consultas do módulo groups. Todas parametrizadas. Grupo excluído (deleted_at) some de todas elas. */
@Repository
class GroupsRepository {

	/** myOrder é a posição que a pessoa escolheu para o grupo; null quando nunca ordenou. */
	record GroupRow(UUID id, String name, String description, String kind, String visibility, UUID createdBy,
			boolean membersCanInvite, Integer inviteTtlHours, boolean calendarEnabled, Instant createdAt,
			String myRole, int memberCount, int pendingInvites, Integer myOrder) {
	}

	/** Posição de paginação: ordem do usuário (sem ordem = fim da lista), depois criação e id, nessa ordem. */
	record ListCursor(int order, Instant createdAt, UUID id) {
	}

	/** Sem posição, o grupo vai para o fim da lista. */
	private static final String ORDER_KEY = "COALESCE(o.position, 2147483647)";

	record MembershipRow(UUID userId, String role, Instant joinedAt) {
	}

	record InviteRow(UUID id, UUID groupId, String token, UUID createdBy, Instant createdAt, Instant expiresAt,
			Instant revokedAt, Instant acceptedAt, String email, String groupName, String kind, String visibility) {
	}

	/**
	 * Participantes e convites por e-mail em aberto do grupo. O limite de 50 conta essa soma.
	 * Convite por e-mail expirado deixa de contar.
	 */
	private static final String GROUP_COLUMNS = """
			g.id, g.name, g.description, g.kind, g.visibility, g.created_by, g.members_can_invite,
			g.invite_ttl_hours, g.calendar_enabled, g.created_at,
			(SELECT count(*) FROM group_memberships c WHERE c.group_id = g.id) AS member_count,
			(SELECT count(*) FROM group_invites i WHERE i.group_id = g.id AND i.email IS NOT NULL
			   AND i.revoked_at IS NULL AND i.accepted_at IS NULL
			   AND (i.expires_at IS NULL OR i.expires_at > now())) AS pending_invites
			""";

	private static final String INVITE_COLUMNS = """
			i.id, i.group_id, i.token, i.created_by, i.created_at, i.expires_at, i.revoked_at, i.accepted_at,
			i.email, g.name AS group_name, g.kind, g.visibility
			""";

	private final JdbcClient jdbc;

	public GroupsRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	/** Trava a linha da pessoa para serializar limites de plano (criar grupo, entrar em grupo). */
	public void lockUser(UUID userId) {
		jdbc.sql("SELECT id FROM users WHERE id = :id FOR UPDATE").param("id", userId).query().singleRow();
	}

	/** Trava a linha do grupo para serializar a contagem de participantes e convites. */
	public void lockGroup(UUID groupId) {
		jdbc.sql("SELECT id FROM groups WHERE id = :id FOR UPDATE").param("id", groupId).query().singleRow();
	}

	/** Plano da conta (users.plan_key). Lido dentro da transação que já travou o usuário. */
	public String planKey(UUID userId) {
		return jdbc.sql("SELECT plan_key FROM users WHERE id = :id")
				.param("id", userId).query(String.class).single();
	}

	public int countCreatedGroups(UUID userId) {
		return jdbc.sql("SELECT count(*) FROM groups WHERE created_by = :id AND deleted_at IS NULL")
				.param("id", userId).query(Integer.class).single();
	}

	public int countMemberships(UUID userId) {
		return jdbc.sql("""
				SELECT count(*) FROM group_memberships m JOIN groups g ON g.id = m.group_id
				WHERE m.user_id = :id AND g.deleted_at IS NULL
				""")
				.param("id", userId).query(Integer.class).single();
	}

	public void insertGroup(UUID id, String name, String description, String kind, String visibility, UUID createdBy,
			Instant now) {
		jdbc.sql("""
				INSERT INTO groups (id, name, description, kind, visibility, created_by, created_at, updated_at)
				VALUES (:id, :name, :description, :kind, :visibility, :createdBy, :now, :now)
				""")
				.param("id", id).param("name", name).param("description", description)
				.param("kind", kind).param("visibility", visibility).param("createdBy", createdBy)
				.param("now", ts(now)).update();
	}

	public void insertMembership(UUID groupId, UUID userId, String role, Instant now) {
		jdbc.sql("""
				INSERT INTO group_memberships (group_id, user_id, role, joined_at)
				VALUES (:groupId, :userId, :role, :now)
				""")
				.param("groupId", groupId).param("userId", userId).param("role", role).param("now", ts(now))
				.update();
	}

	public Optional<GroupRow> findGroup(UUID groupId, UUID viewerId) {
		return jdbc.sql("""
				SELECT %s, m.role AS my_role
				FROM groups g JOIN group_memberships m ON m.group_id = g.id AND m.user_id = :viewer
				WHERE g.id = :groupId AND g.deleted_at IS NULL
				""".formatted(GROUP_COLUMNS))
				.param("groupId", groupId).param("viewer", viewerId)
				.query(GroupsRepository::groupRow).optional();
	}

	/**
	 * Grupos em que a pessoa participa: primeiro a ordem que ela escolheu, depois do mais novo para o mais antigo.
	 * A página seguinte começa depois do cursor (ordem, criação, id), sem pular nem repetir grupos.
	 */
	public List<GroupRow> listGroups(UUID viewerId, ListCursor after, int limit) {
		String keyset = after == null ? "" : """
				AND (%1$s > :cursorOrder
				     OR (%1$s = :cursorOrder AND g.created_at < :cursorAt)
				     OR (%1$s = :cursorOrder AND g.created_at = :cursorAt AND g.id < :cursorId))
				""".formatted(ORDER_KEY);
		var query = jdbc.sql("""
				SELECT %s, m.role AS my_role, o.position AS my_order
				FROM group_memberships m
				JOIN groups g ON g.id = m.group_id
				LEFT JOIN user_group_order o ON o.user_id = m.user_id AND o.group_id = g.id
				WHERE m.user_id = :viewer AND g.deleted_at IS NULL
				%s
				ORDER BY %s, g.created_at DESC, g.id DESC
				LIMIT :limit
				""".formatted(GROUP_COLUMNS, keyset, ORDER_KEY))
				.param("viewer", viewerId)
				.param("limit", limit);
		if (after != null) {
			query = query.param("cursorOrder", after.order())
					.param("cursorAt", ts(after.createdAt()))
					.param("cursorId", after.id());
		}
		return query.query(GroupsRepository::listRow).list();
	}

	/** Grava a ordem da pessoa: posições 0, 1, 2... só para grupos em que ela participa. */
	public void replaceOrder(UUID userId, List<UUID> groupIds) {
		jdbc.sql("DELETE FROM user_group_order WHERE user_id = :user").param("user", userId).update();
		int position = 0;
		for (UUID groupId : new LinkedHashSet<>(groupIds)) {
			position += jdbc.sql("""
					INSERT INTO user_group_order (user_id, group_id, position)
					SELECT m.user_id, m.group_id, :position
					FROM group_memberships m JOIN groups g ON g.id = m.group_id
					WHERE m.user_id = :user AND m.group_id = :groupId AND g.deleted_at IS NULL
					""")
					.param("position", position)
					.param("user", userId)
					.param("groupId", groupId)
					.update();
		}
	}

	public void updateGroup(UUID groupId, String name, String description, String visibility, Instant now) {
		jdbc.sql("""
				UPDATE groups SET name = :name, description = :description, visibility = :visibility,
				                  updated_at = :now
				WHERE id = :id
				""")
				.param("id", groupId).param("name", name).param("description", description)
				.param("visibility", visibility).param("now", ts(now))
				.update();
	}

	public void updateSettings(UUID groupId, boolean membersCanInvite, Integer inviteTtlHours, Instant now) {
		jdbc.sql("""
				UPDATE groups SET members_can_invite = :canInvite, invite_ttl_hours = :ttl, updated_at = :now
				WHERE id = :id
				""")
				.param("id", groupId).param("canInvite", membersCanInvite).param("ttl", inviteTtlHours)
				.param("now", ts(now)).update();
	}

	public void softDeleteGroup(UUID groupId, Instant now) {
		jdbc.sql("UPDATE groups SET deleted_at = :now, updated_at = :now WHERE id = :id AND deleted_at IS NULL")
				.param("id", groupId).param("now", ts(now)).update();
	}

	public Optional<String> roleOf(UUID groupId, UUID userId) {
		return jdbc.sql("""
				SELECT m.role FROM group_memberships m JOIN groups g ON g.id = m.group_id
				WHERE m.group_id = :groupId AND m.user_id = :userId AND g.deleted_at IS NULL
				""")
				.param("groupId", groupId).param("userId", userId).query(String.class).optional();
	}

	public boolean isMember(UUID groupId, UUID userId) {
		return roleOf(groupId, userId).isPresent();
	}

	public int memberCount(UUID groupId) {
		return jdbc.sql("SELECT count(*) FROM group_memberships WHERE group_id = :groupId")
				.param("groupId", groupId).query(Integer.class).single();
	}

	public List<MembershipRow> members(UUID groupId) {
		return jdbc.sql("""
				SELECT user_id, role, joined_at FROM group_memberships
				WHERE group_id = :groupId ORDER BY joined_at, user_id
				""")
				.param("groupId", groupId).query((rs, n) -> new MembershipRow(
						rs.getObject("user_id", UUID.class), rs.getString("role"), instant(rs, "joined_at")))
				.list();
	}

	public int adminCount(UUID groupId) {
		return jdbc.sql("SELECT count(*) FROM group_memberships WHERE group_id = :groupId AND role = 'ADMIN'")
				.param("groupId", groupId).query(Integer.class).single();
	}

	public Optional<UUID> oldestOtherMember(UUID groupId, UUID exceptUserId) {
		return jdbc.sql("""
				SELECT user_id FROM group_memberships WHERE group_id = :groupId AND user_id <> :except
				ORDER BY joined_at, user_id LIMIT 1
				""")
				.param("groupId", groupId).param("except", exceptUserId).query(UUID.class).optional();
	}

	public void setRole(UUID groupId, UUID userId, String role) {
		jdbc.sql("UPDATE group_memberships SET role = :role WHERE group_id = :groupId AND user_id = :userId")
				.param("role", role).param("groupId", groupId).param("userId", userId).update();
	}

	/** Vagas ocupadas: participantes mais convites por e-mail em aberto e não vencidos. */
	public int seatsTaken(UUID groupId) {
		return jdbc.sql("""
				SELECT (SELECT count(*) FROM group_memberships WHERE group_id = :groupId)
				     + (SELECT count(*) FROM group_invites WHERE group_id = :groupId AND email IS NOT NULL
				          AND revoked_at IS NULL AND accepted_at IS NULL
				          AND (expires_at IS NULL OR expires_at > now()))
				""")
				.param("groupId", groupId).query(Integer.class).single();
	}

	public void deleteMembership(UUID groupId, UUID userId) {
		jdbc.sql("DELETE FROM group_memberships WHERE group_id = :groupId AND user_id = :userId")
				.param("groupId", groupId).param("userId", userId).update();
	}

	public void insertInvite(UUID id, UUID groupId, String token, UUID createdBy, Instant now, Instant expiresAt,
			String email) {
		jdbc.sql("""
				INSERT INTO group_invites (id, group_id, token, created_by, created_at, expires_at, email)
				VALUES (:id, :groupId, :token, :createdBy, :now, :expiresAt, :email)
				""")
				.param("id", id).param("groupId", groupId).param("token", token).param("createdBy", createdBy)
				.param("now", ts(now)).param("expiresAt", expiresAt == null ? null : ts(expiresAt))
				.param("email", email)
				.update();
	}

	/** Convites ativos (não revogados, não usados) do grupo, do mais novo para o mais antigo. */
	public List<InviteRow> activeInvites(UUID groupId) {
		return jdbc.sql("""
				SELECT %s
				FROM group_invites i JOIN groups g ON g.id = i.group_id
				WHERE i.group_id = :groupId AND i.revoked_at IS NULL AND i.accepted_at IS NULL
				  AND g.deleted_at IS NULL
				ORDER BY i.created_at DESC, i.id DESC
				""".formatted(INVITE_COLUMNS))
				.param("groupId", groupId).query(GroupsRepository::inviteRow).list();
	}

	public Optional<InviteRow> findInviteByToken(String token) {
		return jdbc.sql("""
				SELECT %s
				FROM group_invites i JOIN groups g ON g.id = i.group_id
				WHERE i.token = :token AND g.deleted_at IS NULL
				""".formatted(INVITE_COLUMNS))
				.param("token", token)
				.query(GroupsRepository::inviteRow)
				.optional();
	}

	/** Revoga o convite. Devolve false se não existe no grupo ou já estava revogado. */
	public boolean revokeInvite(UUID groupId, UUID inviteId, Instant now) {
		return jdbc.sql("""
				UPDATE group_invites SET revoked_at = :now
				WHERE id = :inviteId AND group_id = :groupId AND revoked_at IS NULL AND accepted_at IS NULL
				""")
				.param("now", ts(now)).param("inviteId", inviteId).param("groupId", groupId)
				.update() == 1;
	}

	/** Revoga convites por e-mail vencidos do grupo, para liberar o e-mail para um convite novo. */
	public void revokeExpiredEmailInvites(UUID groupId, Instant now) {
		jdbc.sql("""
				UPDATE group_invites SET revoked_at = :now
				WHERE group_id = :groupId AND email IS NOT NULL AND revoked_at IS NULL AND accepted_at IS NULL
				  AND expires_at IS NOT NULL AND expires_at <= :now
				""")
				.param("now", ts(now)).param("groupId", groupId).update();
	}

	/** E-mails com convite por e-mail em aberto no grupo. */
	public Set<String> openInviteEmails(UUID groupId) {
		return Set.copyOf(jdbc.sql("""
				SELECT email FROM group_invites
				WHERE group_id = :groupId AND email IS NOT NULL AND revoked_at IS NULL AND accepted_at IS NULL
				""")
				.param("groupId", groupId).query(String.class).list());
	}

	/** Marca o convite por e-mail como usado. Devolve false se já foi usado ou revogado. */
	public boolean acceptEmailInvite(UUID inviteId, UUID userId, Instant now) {
		return jdbc.sql("""
				UPDATE group_invites SET accepted_at = :now, accepted_by = :userId
				WHERE id = :inviteId AND accepted_at IS NULL AND revoked_at IS NULL
				""")
				.param("now", ts(now)).param("userId", userId).param("inviteId", inviteId)
				.update() == 1;
	}

	private static GroupRow groupRow(ResultSet rs, int n) throws SQLException {
		return new GroupRow(
				rs.getObject("id", UUID.class),
				rs.getString("name"),
				rs.getString("description"),
				rs.getString("kind"),
				rs.getString("visibility"),
				rs.getObject("created_by", UUID.class),
				rs.getBoolean("members_can_invite"),
				rs.getObject("invite_ttl_hours") == null ? null : rs.getInt("invite_ttl_hours"),
				rs.getBoolean("calendar_enabled"),
				instant(rs, "created_at"),
				rs.getString("my_role"),
				rs.getInt("member_count"),
				rs.getInt("pending_invites"),
				null);
	}

	/** Linha da listagem: a de groupRow mais a posição que a pessoa escolheu. */
	private static GroupRow listRow(ResultSet rs, int n) throws SQLException {
		GroupRow base = groupRow(rs, n);
		return new GroupRow(base.id(), base.name(), base.description(), base.kind(), base.visibility(),
				base.createdBy(), base.membersCanInvite(), base.inviteTtlHours(), base.calendarEnabled(),
				base.createdAt(), base.myRole(), base.memberCount(), base.pendingInvites(),
				rs.getObject("my_order") == null ? null : rs.getInt("my_order"));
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
				instant(rs, "accepted_at"),
				rs.getString("email"),
				rs.getString("group_name"),
				rs.getString("kind"),
				rs.getString("visibility"));
	}

	private static Instant instant(ResultSet rs, String column) throws SQLException {
		OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
		return value == null ? null : value.toInstant();
	}

	private static OffsetDateTime ts(Instant instant) {
		return instant.atOffset(ZoneOffset.UTC);
	}
}
