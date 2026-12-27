-- Módulo groups (onboarding): estado do onboarding por pessoa.
-- Sem linha = onboarding não iniciado. completed_at preenchido = concluído (criou grupo ou pulou).

CREATE TABLE onboarding_states (
    user_id      uuid PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    purpose      text CHECK (purpose IN ('COUPLE', 'FRIENDS')),
    completed_at timestamptz,
    updated_at   timestamptz NOT NULL
);
