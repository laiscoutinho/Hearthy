-- Módulo groups: grupos, participação, convites e pedidos de entrada.
-- Exclusão do grupo é lógica (deleted_at): some na hora; a purga definitiva fica para depois.

CREATE TABLE groups (
    id                 uuid PRIMARY KEY,
    name               text NOT NULL CHECK (char_length(name) BETWEEN 1 AND 60),
    description        text CHECK (description IS NULL OR char_length(description) <= 280),
    kind               text NOT NULL CHECK (kind IN ('COUPLE', 'FRIENDS')),
    created_by         uuid NOT NULL REFERENCES users (id),
    members_can_invite boolean NOT NULL DEFAULT false,
    invite_ttl_hours   integer CHECK (invite_ttl_hours IS NULL OR invite_ttl_hours > 0),
    calendar_enabled   boolean NOT NULL DEFAULT false,
    created_at         timestamptz NOT NULL,
    updated_at         timestamptz NOT NULL,
    deleted_at         timestamptz
);

CREATE INDEX groups_created_by_idx ON groups (created_by) WHERE deleted_at IS NULL;
CREATE INDEX groups_list_idx ON groups (created_at DESC, id DESC) WHERE deleted_at IS NULL;

CREATE TABLE group_memberships (
    group_id  uuid NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    user_id   uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role      text NOT NULL CHECK (role IN ('ADMIN', 'MEMBER')),
    joined_at timestamptz NOT NULL,
    PRIMARY KEY (group_id, user_id)
);

CREATE INDEX group_memberships_user_idx ON group_memberships (user_id, joined_at);

CREATE TABLE group_invites (
    id         uuid PRIMARY KEY,
    group_id   uuid NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    -- Token de convite é capacidade de pedido, não de acesso: a entrada ainda depende de aprovação.
    token      text NOT NULL UNIQUE CHECK (char_length(token) >= 32),
    created_by uuid NOT NULL REFERENCES users (id),
    created_at timestamptz NOT NULL,
    expires_at timestamptz,
    revoked_at timestamptz
);

CREATE INDEX group_invites_group_idx ON group_invites (group_id) WHERE revoked_at IS NULL;

CREATE TABLE group_join_requests (
    id         uuid PRIMARY KEY,
    group_id   uuid NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    user_id    uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    invite_id  uuid REFERENCES group_invites (id) ON DELETE SET NULL,
    status     text NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'DECLINED')),
    created_at timestamptz NOT NULL,
    decided_at timestamptz,
    decided_by uuid REFERENCES users (id) ON DELETE SET NULL,
    CHECK ((status = 'PENDING') = (decided_at IS NULL))
);

-- No máximo um pedido pendente por pessoa e grupo. Recusado pode pedir de novo (linha nova).
CREATE UNIQUE INDEX group_join_requests_one_pending_idx
    ON group_join_requests (group_id, user_id) WHERE status = 'PENDING';
CREATE INDEX group_join_requests_group_status_idx ON group_join_requests (group_id, status, created_at);
