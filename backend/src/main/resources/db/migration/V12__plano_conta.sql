-- Plano de cada conta. Hoje todas ficam em GRATIS: ainda não existe gateway de pagamento,
-- então nada muda o plano pela aplicação. Quando o pagamento existir, ele só precisa atualizar esta coluna.
ALTER TABLE users
    ADD COLUMN plan_key text NOT NULL DEFAULT 'GRATIS'
        CHECK (plan_key IN ('GRATIS', 'CHAMA', 'FOGUEIRA'));
