-- Módulo notifications: caixa de entrada por pessoa e preferências por tipo e canal.
-- Preferências guardam só o que foi escolhido. Ausente significa padrão (decisoes.md).

CREATE TABLE notifications (
    id         uuid PRIMARY KEY,
    user_id    uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type       text NOT NULL CHECK (type IN ('GROUP_INVITE', 'JOIN_REQUEST', 'JOIN_APPROVED', 'MESSAGE',
               'POLL_CREATED', 'POLL_CLOSED', 'SPECIAL_DATE', 'LETTER_RECEIVED', 'GIFT_RECEIVED',
               'OFFER_RECEIVED', 'OFFER_ACCEPTED', 'OFFER_DECLINED', 'ARCHIVE_WARNING',
               'DELETION_WARNING', 'ACCOUNT_LOCKED')),
    title      text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 120),
    body       text NOT NULL CHECK (char_length(body) BETWEEN 1 AND 500),
    group_id   uuid REFERENCES groups (id) ON DELETE SET NULL,
    read_at    timestamptz,
    created_at timestamptz NOT NULL
);

CREATE INDEX notifications_inbox_idx ON notifications (user_id, created_at DESC, id DESC);
CREATE INDEX notifications_unread_idx ON notifications (user_id, created_at DESC, id DESC) WHERE read_at IS NULL;

CREATE TABLE notification_preferences (
    user_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type    text NOT NULL CHECK (type IN ('GROUP_INVITE', 'JOIN_REQUEST', 'JOIN_APPROVED', 'MESSAGE',
            'POLL_CREATED', 'POLL_CLOSED', 'SPECIAL_DATE', 'LETTER_RECEIVED', 'GIFT_RECEIVED',
            'OFFER_RECEIVED', 'OFFER_ACCEPTED', 'OFFER_DECLINED', 'ARCHIVE_WARNING',
            'DELETION_WARNING', 'ACCOUNT_LOCKED')),
    channel text NOT NULL CHECK (channel IN ('IN_APP', 'EMAIL')),
    enabled boolean NOT NULL,
    PRIMARY KEY (user_id, type, channel)
);
