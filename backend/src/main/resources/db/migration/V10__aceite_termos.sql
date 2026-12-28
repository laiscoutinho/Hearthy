-- Aceite dos Termos de uso e da Política de privacidade (prova para a LGPD).
-- Conta sem terms_accepted_at ainda não aceitou: o frontend pede o aceite antes de liberar a plataforma.
ALTER TABLE users
    ADD COLUMN terms_version text,
    ADD COLUMN terms_accepted_at timestamptz;
