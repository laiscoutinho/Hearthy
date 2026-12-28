-- Login com Google. Conta criada pelo Google não tem senha até o usuário definir uma (recuperação de senha).
ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;

-- Vínculo entre a conta local e o identificador estável do Google (sub). O e-mail muda; o sub não.
CREATE TABLE user_google_accounts (
    user_id    uuid PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    google_sub text NOT NULL UNIQUE,
    email      text NOT NULL,
    created_at timestamptz NOT NULL
);
