-- Grupos fechados e públicos; convites por e-mail; pedidos de entrada removidos.
-- Grupo fechado: entra só quem recebe convite por e-mail. Grupo público: qualquer pessoa com o link entra direto.

ALTER TABLE groups
    ADD visibility text NOT NULL DEFAULT 'CLOSED' CHECK (visibility IN ('CLOSED', 'PUBLIC'));

-- Convite por e-mail tem e-mail preenchido; convite por link não tem.
-- accepted_at marca o convite de e-mail já usado (ele é de uso único).
ALTER TABLE group_invites
    ADD email text CHECK (email IS NULL OR (email = lower(email) AND char_length(email) <= 254)),
    ADD accepted_at timestamptz,
    ADD accepted_by uuid REFERENCES users (id) ON DELETE SET NULL;

-- Um convite aberto por e-mail por grupo.
CREATE UNIQUE INDEX group_invites_open_email_idx
    ON group_invites (group_id, email)
    WHERE email IS NOT NULL AND revoked_at IS NULL AND accepted_at IS NULL;

DROP TABLE group_join_requests;
