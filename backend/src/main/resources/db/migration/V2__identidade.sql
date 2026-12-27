-- Módulo identity: contas, sessões por cookie e tokens de e-mail.
-- Tokens (sessão, refresh e verificação) são guardados só como hash SHA-256.

CREATE TABLE users (
    id                uuid PRIMARY KEY,
    email             text NOT NULL UNIQUE CHECK (email = lower(email) AND char_length(email) <= 254),
    password_hash     text NOT NULL,
    display_name      text NOT NULL CHECK (char_length(display_name) BETWEEN 2 AND 60),
    email_verified_at timestamptz,
    failed_logins     integer NOT NULL DEFAULT 0 CHECK (failed_logins >= 0),
    locked_until      timestamptz,
    created_at        timestamptz NOT NULL,
    updated_at        timestamptz NOT NULL
);

CREATE TABLE sessions (
    id                          uuid PRIMARY KEY,
    user_id                     uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    access_token_hash           text NOT NULL UNIQUE,
    access_expires_at           timestamptz NOT NULL,
    refresh_token_hash          text NOT NULL UNIQUE,
    previous_refresh_token_hash text UNIQUE,
    refresh_expires_at          timestamptz NOT NULL,
    created_at                  timestamptz NOT NULL,
    revoked_at                  timestamptz
);

CREATE INDEX sessions_user_active_idx ON sessions (user_id, created_at) WHERE revoked_at IS NULL;

CREATE TABLE email_tokens (
    id         uuid PRIMARY KEY,
    user_id    uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    purpose    text NOT NULL CHECK (purpose IN ('VERIFY_EMAIL')),
    token_hash text NOT NULL UNIQUE,
    expires_at timestamptz NOT NULL,
    used_at    timestamptz,
    created_at timestamptz NOT NULL
);
