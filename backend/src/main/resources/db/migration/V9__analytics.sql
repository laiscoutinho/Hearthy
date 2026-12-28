-- Eventos anônimos de uso (cliques e páginas vistas), só de quem aceitou todos os cookies.
-- Não guarda IP, usuário, cookie, nem o que a pessoa digita. A rota guarda só o caminho do site
-- (IDs longos viram ":id" antes de chegar aqui).
CREATE TABLE analytics_events (
    id              BIGSERIAL PRIMARY KEY,
    occurred_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    kind            VARCHAR(16) NOT NULL CHECK (kind IN ('pageview', 'click')),
    path            VARCHAR(200) NOT NULL,
    target          VARCHAR(120),
    viewport_width  INTEGER CHECK (viewport_width BETWEEN 0 AND 10000),
    viewport_height INTEGER CHECK (viewport_height BETWEEN 0 AND 10000),
    x_pct           NUMERIC(5, 2) CHECK (x_pct BETWEEN 0 AND 100),
    y_pct           NUMERIC(5, 2) CHECK (y_pct BETWEEN 0 AND 100),
    lang            VARCHAR(5)
);

CREATE INDEX analytics_events_path_idx ON analytics_events (path, kind, occurred_at);
