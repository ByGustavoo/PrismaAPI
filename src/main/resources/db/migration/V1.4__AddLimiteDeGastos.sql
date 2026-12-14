CREATE TABLE IF NOT EXISTS prisma.limites_gastos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    renda_ativa BOOLEAN NOT NULL DEFAULT TRUE,
    percentual_renda SMALLINT NOT NULL DEFAULT 80,
    costume_ativo BOOLEAN NOT NULL DEFAULT TRUE,
    percentual_costume SMALLINT NOT NULL DEFAULT 10,
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT limites_gastos_percentual_renda_check CHECK (percentual_renda BETWEEN 10 AND 100),
    CONSTRAINT limites_gastos_percentual_costume_check CHECK (percentual_costume BETWEEN 0 AND 50)
);