-- Confirmação de e-mail por código de 6 dígitos (antes: link com token).
-- O hash passa a cobrir usuário + código, então dois usuários podem ter o mesmo código ao mesmo tempo.
-- attempts conta códigos errados; ao chegar ao limite o código é inutilizado.

ALTER TABLE email_tokens DROP CONSTRAINT email_tokens_token_hash_key;
ALTER TABLE email_tokens ADD attempts integer NOT NULL DEFAULT 0 CHECK (attempts >= 0);
CREATE INDEX email_tokens_user_purpose_idx ON email_tokens (user_id, purpose);
