-- Preferências que a pessoa muda e que ficam na conta: fundo da tela inicial, foto de perfil
-- e a ordem dos grupos na listagem. Valem em qualquer aparelho até a pessoa mudar de novo.

ALTER TABLE users
    ADD COLUMN background_key text NOT NULL DEFAULT 'PRAIA'
        CHECK (background_key IN ('PRAIA', 'CASA', 'FLORESTA'));

-- Foto de perfil fica no próprio banco (Postgres local ou Neon). Limite de 2 MB, em JPEG, PNG ou WebP.
CREATE TABLE user_avatars (
    user_id      uuid PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    content_type text NOT NULL CHECK (content_type IN ('image/jpeg', 'image/png', 'image/webp')),
    data         bytea NOT NULL CHECK (octet_length(data) BETWEEN 1 AND 2097152),
    updated_at   timestamptz NOT NULL
);

-- Posição que a pessoa escolheu para cada grupo. Grupo sem posição vai depois dos ordenados, do mais novo ao mais antigo.
CREATE TABLE user_group_order (
    user_id  uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    group_id uuid NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    position integer NOT NULL CHECK (position >= 0),
    PRIMARY KEY (user_id, group_id)
);
