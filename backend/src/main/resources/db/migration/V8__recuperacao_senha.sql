-- Recuperação de senha usa a mesma tabela de códigos de 6 dígitos, com um propósito novo.
ALTER TABLE email_tokens DROP CONSTRAINT email_tokens_purpose_check;
ALTER TABLE email_tokens ADD CONSTRAINT email_tokens_purpose_check
    CHECK (purpose IN ('VERIFY_EMAIL', 'PASSWORD_RESET'));
