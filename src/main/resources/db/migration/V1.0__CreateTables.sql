CREATE EXTENSION IF NOT EXISTS unaccent SCHEMA public;

CREATE TABLE IF NOT EXISTS prisma.categorias (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome VARCHAR(60) NOT NULL,
    tipo VARCHAR(10) NOT NULL,
    token_cor SMALLINT NOT NULL,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT categorias_nome_tamanho_minimo CHECK (char_length(trim(nome)) >= 2),
    CONSTRAINT categorias_tipo_check CHECK (tipo IN ('RECEITA', 'DESPESA')),
    CONSTRAINT categorias_token_cor_check CHECK (token_cor BETWEEN 1 AND 16),
    CONSTRAINT categorias_nome_tipo_unico UNIQUE (nome, tipo)
);

CREATE INDEX IF NOT EXISTS categorias_tipo_idx ON prisma.categorias (tipo);

CREATE TABLE IF NOT EXISTS prisma.contas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome VARCHAR(80) NOT NULL,
    instituicao VARCHAR(80) NOT NULL,
    tipo VARCHAR(16) NOT NULL,
    saldo NUMERIC(14,2) NOT NULL DEFAULT 0,
    situacao VARCHAR(10) NOT NULL DEFAULT 'ATIVO',
    incluir_no_total BOOLEAN NOT NULL DEFAULT TRUE,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT contas_nome_tamanho_minimo CHECK (char_length(trim(nome)) >= 2),
    CONSTRAINT contas_instituicao_tamanho_minimo CHECK (char_length(trim(instituicao)) >= 2),
    CONSTRAINT contas_tipo_check CHECK (tipo IN ('CORRENTE', 'SALARIO', 'OUTRA')),
    CONSTRAINT contas_situacao_check CHECK (situacao IN ('ATIVO', 'INATIVO')),
    CONSTRAINT contas_nome_instituicao_unico UNIQUE (nome, instituicao)
);

CREATE INDEX IF NOT EXISTS contas_total_idx ON prisma.contas (situacao, incluir_no_total);

CREATE TABLE IF NOT EXISTS prisma.cartoes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome VARCHAR(80) NOT NULL,
    instituicao VARCHAR(80) NOT NULL,
    tipo VARCHAR(16) NOT NULL,
    situacao VARCHAR(10) NOT NULL DEFAULT 'ATIVO',
    bandeira VARCHAR(40),
    ultimos_digitos VARCHAR(4),
    limite_credito NUMERIC(14,2),
    dia_fechamento SMALLINT,
    dia_vencimento SMALLINT,
    id_conta UUID,
    saldo NUMERIC(14,2),
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT cartoes_conta_fk FOREIGN KEY (id_conta) REFERENCES prisma.contas(id) ON DELETE RESTRICT,
    CONSTRAINT cartoes_nome_tamanho_minimo CHECK (char_length(trim(nome)) >= 2),
    CONSTRAINT cartoes_instituicao_tamanho_minimo CHECK (char_length(trim(instituicao)) >= 2),
    CONSTRAINT cartoes_tipo_check CHECK (tipo IN ('CREDITO', 'DEBITO', 'VALE_ALIMENTACAO', 'VALE_REFEICAO')),
    CONSTRAINT cartoes_situacao_check CHECK (situacao IN ('ATIVO', 'INATIVO')),
    CONSTRAINT cartoes_ultimos_digitos_check CHECK (ultimos_digitos IS NULL OR ultimos_digitos ~ '^[0-9]{4}$'),
    CONSTRAINT cartoes_dia_fechamento_check CHECK (dia_fechamento IS NULL OR dia_fechamento BETWEEN 1 AND 31),
    CONSTRAINT cartoes_dia_vencimento_check CHECK (dia_vencimento IS NULL OR dia_vencimento BETWEEN 1 AND 31),
    CONSTRAINT cartoes_campos_por_tipo_check CHECK (
        CASE tipo
            WHEN 'CREDITO' THEN
                limite_credito IS NOT NULL AND limite_credito > 0
                AND dia_fechamento IS NOT NULL AND dia_vencimento IS NOT NULL
                AND saldo IS NULL
            WHEN 'DEBITO' THEN
                id_conta IS NOT NULL
                AND limite_credito IS NULL AND dia_fechamento IS NULL
                AND dia_vencimento IS NULL AND saldo IS NULL
            ELSE
                saldo IS NOT NULL
                AND limite_credito IS NULL AND dia_fechamento IS NULL
                AND dia_vencimento IS NULL AND id_conta IS NULL
        END
    )
);

CREATE INDEX IF NOT EXISTS cartoes_tipo_situacao_idx ON prisma.cartoes (tipo, situacao);

CREATE INDEX IF NOT EXISTS cartoes_conta_idx ON prisma.cartoes (id_conta);

CREATE TABLE IF NOT EXISTS prisma.compras_parceladas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    descricao VARCHAR(160) NOT NULL,
    valor_total NUMERIC(14,2) NOT NULL,
    parcelas SMALLINT NOT NULL,
    data_compra DATE NOT NULL,
    primeiro_mes DATE NOT NULL,
    id_cartao UUID NOT NULL,
    id_categoria UUID,
    observacoes TEXT,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT compras_parceladas_cartao_fk FOREIGN KEY (id_cartao) REFERENCES prisma.cartoes(id) ON DELETE RESTRICT,
    CONSTRAINT compras_parceladas_categoria_fk FOREIGN KEY (id_categoria) REFERENCES prisma.categorias(id) ON DELETE RESTRICT,
    CONSTRAINT compras_parceladas_descricao_tamanho_minimo CHECK (char_length(trim(descricao)) >= 2),
    CONSTRAINT compras_parceladas_valor_total_positivo CHECK (valor_total > 0),
    CONSTRAINT compras_parceladas_parcelas_check CHECK (parcelas BETWEEN 1 AND 48),
    CONSTRAINT compras_parceladas_primeiro_mes_check CHECK (date_trunc('month', primeiro_mes) = primeiro_mes)
);

CREATE INDEX IF NOT EXISTS compras_parceladas_cartao_mes_idx ON prisma.compras_parceladas (id_cartao, primeiro_mes);

CREATE INDEX IF NOT EXISTS compras_parceladas_categoria_idx ON prisma.compras_parceladas (id_categoria);

CREATE TABLE IF NOT EXISTS prisma.parcelas_pagas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_compra_parcelada UUID NOT NULL,
    numero SMALLINT NOT NULL,
    data_pagamento DATE NOT NULL,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT parcelas_pagas_compra_parcelada_fk FOREIGN KEY (id_compra_parcelada) REFERENCES prisma.compras_parceladas(id) ON DELETE CASCADE,
    CONSTRAINT parcelas_pagas_numero_check CHECK (numero BETWEEN 1 AND 48),
    CONSTRAINT parcelas_pagas_sem_duplicata UNIQUE (id_compra_parcelada, numero)
);

CREATE TABLE IF NOT EXISTS prisma.investimentos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome VARCHAR(120) NOT NULL,
    classe_ativo VARCHAR(16) NOT NULL,
    instituicao VARCHAR(80) NOT NULL,
    aportado NUMERIC(14,2) NOT NULL,
    valor_atual NUMERIC(14,2) NOT NULL,
    data_inicio DATE NOT NULL,
    data_ultima_movimentacao DATE NOT NULL,
    observacoes TEXT,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    reserva_emergencia BOOLEAN NOT NULL DEFAULT FALSE,
    codigo VARCHAR(12),
    quantidade NUMERIC(18, 8),
    cotacao NUMERIC(14, 2),
    CONSTRAINT investimentos_nome_tamanho_minimo CHECK (char_length(trim(nome)) >= 2),
    CONSTRAINT investimentos_instituicao_tamanho_minimo CHECK (char_length(trim(instituicao)) >= 2),
    CONSTRAINT investimentos_classe_ativo_check CHECK (classe_ativo IN (
        'RENDA_FIXA', 'CDB', 'RDB', 'TESOURO', 'POUPANCA', 'PREVIDENCIA', 'ACOES', 'ETF', 'FUNDOS', 'CRIPTO', 'OUTROS'
    )),
    CONSTRAINT investimentos_aportado_nao_negativo CHECK (aportado >= 0),
    CONSTRAINT investimentos_valor_atual_check CHECK (valor_atual >= 0),
    CONSTRAINT investimentos_data_inicio_nao_futura CHECK (data_inicio <= CURRENT_DATE),
    CONSTRAINT investimentos_quantidade_nao_negativa CHECK (quantidade >= 0),
    CONSTRAINT investimentos_cotacao_nao_negativa CHECK (cotacao >= 0),
    CONSTRAINT investimentos_posicao_so_em_acoes_check CHECK (
        classe_ativo = 'ACOES' OR (codigo IS NULL AND quantidade IS NULL AND cotacao IS NULL)
    )
);

CREATE INDEX IF NOT EXISTS investimentos_classe_ativo_idx ON prisma.investimentos (classe_ativo);

CREATE INDEX IF NOT EXISTS investimentos_data_inicio_idx ON prisma.investimentos (data_inicio);

CREATE INDEX IF NOT EXISTS investimentos_reserva_emergencia_idx ON prisma.investimentos (reserva_emergencia) WHERE reserva_emergencia;

CREATE TABLE IF NOT EXISTS prisma.movimentacoes_investimento (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_investimento UUID NOT NULL,
    tipo VARCHAR(10) NOT NULL,
    data DATE NOT NULL,
    valor NUMERIC(14,2),
    saldo_informado NUMERIC(14,2),
    descricao VARCHAR(160),
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    id_conta UUID,
    quantidade NUMERIC(18, 8),
    preco_unitario NUMERIC(14, 2),
    taxas NUMERIC(14, 2),
    CONSTRAINT movimentacoes_investimento_investimento_fk FOREIGN KEY (id_investimento) REFERENCES prisma.investimentos(id) ON DELETE CASCADE,
    CONSTRAINT movimentacoes_investimento_conta_fk FOREIGN KEY (id_conta) REFERENCES prisma.contas(id) ON DELETE RESTRICT,
    CONSTRAINT movimentacoes_investimento_tipo_check CHECK (tipo IN ('APORTE', 'RESGATE', 'RENDIMENTO')),
    CONSTRAINT movimentacoes_investimento_data_nao_futura CHECK (data <= CURRENT_DATE),
    CONSTRAINT movimentacoes_investimento_valores_por_tipo_check CHECK (
        CASE tipo
            WHEN 'RENDIMENTO' THEN saldo_informado IS NOT NULL AND saldo_informado >= 0 AND valor IS NULL AND id_conta IS NULL
            ELSE valor IS NOT NULL AND valor > 0 AND saldo_informado IS NULL
        END
    ),
    CONSTRAINT movimentacoes_investimento_quantidade_positiva CHECK (quantidade > 0),
    CONSTRAINT movimentacoes_investimento_preco_unitario_nao_negativo CHECK (preco_unitario >= 0),
    CONSTRAINT movimentacoes_investimento_taxas_nao_negativas CHECK (taxas >= 0),
    CONSTRAINT movimentacoes_investimento_quantidade_com_preco_check CHECK (
        (quantidade IS NULL OR preco_unitario IS NOT NULL)
        AND (taxas IS NULL OR quantidade IS NOT NULL)
        AND (tipo = 'RENDIMENTO' OR (quantidade IS NULL) = (preco_unitario IS NULL))
    )
);

CREATE INDEX IF NOT EXISTS movimentacoes_investimento_ordem_idx
    ON prisma.movimentacoes_investimento (id_investimento, data, data_criacao);

CREATE INDEX IF NOT EXISTS movimentacoes_investimento_conta_idx ON prisma.movimentacoes_investimento (id_conta) WHERE id_conta IS NOT NULL;

CREATE TABLE IF NOT EXISTS prisma.recorrentes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    descricao VARCHAR(160) NOT NULL,
    valor NUMERIC(14,2) NOT NULL,
    frequencia VARCHAR(12) NOT NULL,
    proximo_vencimento DATE NOT NULL,
    situacao VARCHAR(10) NOT NULL DEFAULT 'ATIVO',
    id_categoria UUID,
    id_conta UUID,
    id_cartao UUID,
    observacoes TEXT,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    tipo VARCHAR(10) NOT NULL DEFAULT 'DESPESA',
    lancar_automaticamente BOOLEAN NOT NULL DEFAULT FALSE,
    dia_vencimento SMALLINT NOT NULL,
    CONSTRAINT recorrentes_categoria_fk FOREIGN KEY (id_categoria) REFERENCES prisma.categorias(id) ON DELETE RESTRICT,
    CONSTRAINT recorrentes_conta_fk FOREIGN KEY (id_conta) REFERENCES prisma.contas(id) ON DELETE RESTRICT,
    CONSTRAINT recorrentes_cartao_fk FOREIGN KEY (id_cartao) REFERENCES prisma.cartoes(id) ON DELETE RESTRICT,
    CONSTRAINT recorrentes_descricao_tamanho_minimo CHECK (char_length(trim(descricao)) >= 2),
    CONSTRAINT recorrentes_valor_positivo CHECK (valor > 0),
    CONSTRAINT recorrentes_frequencia_check CHECK (frequencia IN (
        'SEMANAL', 'QUINZENAL', 'MENSAL', 'BIMESTRAL', 'TRIMESTRAL', 'SEMESTRAL', 'ANUAL'
    )),
    CONSTRAINT recorrentes_situacao_check CHECK (situacao IN ('ATIVO', 'PAUSADO')),
    CONSTRAINT recorrentes_origem_unica_check CHECK (num_nonnulls(id_conta, id_cartao) = 1),
    CONSTRAINT recorrentes_tipo_check CHECK (tipo IN ('RECEITA', 'DESPESA')),
    CONSTRAINT recorrentes_lancamento_automatico_categoria_check CHECK (NOT lancar_automaticamente OR id_categoria IS NOT NULL),
    CONSTRAINT recorrentes_dia_vencimento_check CHECK (dia_vencimento BETWEEN 1 AND 31)
);

CREATE INDEX IF NOT EXISTS recorrentes_situacao_vencimento_idx
    ON prisma.recorrentes (situacao, proximo_vencimento);

CREATE INDEX IF NOT EXISTS recorrentes_categoria_idx ON prisma.recorrentes (id_categoria);

CREATE INDEX IF NOT EXISTS recorrentes_conta_idx ON prisma.recorrentes (id_conta);

CREATE INDEX IF NOT EXISTS recorrentes_cartao_idx ON prisma.recorrentes (id_cartao);

CREATE TABLE IF NOT EXISTS prisma.lancamentos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    descricao VARCHAR(160) NOT NULL,
    valor NUMERIC(14,2) NOT NULL,
    tipo VARCHAR(14) NOT NULL,
    situacao VARCHAR(10) NOT NULL,
    forma VARCHAR(14) NOT NULL,
    data DATE NOT NULL,
    id_categoria UUID,
    id_conta UUID,
    id_cartao UUID,
    id_conta_destino UUID,
    observacoes TEXT,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    data_pagamento_fatura DATE,
    id_parcela_paga UUID,
    id_conta_pagamento_fatura UUID,
    id_movimentacao_investimento UUID,
    id_recorrente UUID,
    CONSTRAINT lancamentos_categoria_fk FOREIGN KEY (id_categoria) REFERENCES prisma.categorias(id) ON DELETE RESTRICT,
    CONSTRAINT lancamentos_conta_fk FOREIGN KEY (id_conta) REFERENCES prisma.contas(id) ON DELETE RESTRICT,
    CONSTRAINT lancamentos_cartao_fk FOREIGN KEY (id_cartao) REFERENCES prisma.cartoes(id) ON DELETE RESTRICT,
    CONSTRAINT lancamentos_conta_destino_fk FOREIGN KEY (id_conta_destino) REFERENCES prisma.contas(id) ON DELETE RESTRICT,
    CONSTRAINT lancamentos_parcela_paga_fk FOREIGN KEY (id_parcela_paga) REFERENCES prisma.parcelas_pagas(id) ON DELETE SET NULL,
    CONSTRAINT lancamentos_conta_pagamento_fatura_fk FOREIGN KEY (id_conta_pagamento_fatura) REFERENCES prisma.contas(id) ON DELETE RESTRICT,
    CONSTRAINT lancamentos_movimentacao_investimento_fk FOREIGN KEY (id_movimentacao_investimento) REFERENCES prisma.movimentacoes_investimento(id) ON DELETE RESTRICT,
    CONSTRAINT lancamentos_recorrente_fk FOREIGN KEY (id_recorrente) REFERENCES prisma.recorrentes(id) ON DELETE SET NULL,
    CONSTRAINT lancamentos_descricao_tamanho_minimo CHECK (char_length(trim(descricao)) >= 2),
    CONSTRAINT lancamentos_valor_positivo CHECK (valor > 0),
    CONSTRAINT lancamentos_tipo_check CHECK (tipo IN ('RECEITA', 'DESPESA', 'TRANSFERENCIA')),
    CONSTRAINT lancamentos_situacao_check CHECK (situacao IN ('PAGO', 'PENDENTE', 'AGENDADO')),
    CONSTRAINT lancamentos_forma_check CHECK (forma IN ('CONTA', 'CARTAO_CREDITO', 'PIX', 'DINHEIRO')),
    CONSTRAINT lancamentos_origem_unica_check CHECK (
        num_nonnulls(id_conta, id_cartao) = 1
        OR (id_movimentacao_investimento IS NOT NULL AND id_conta IS NULL AND id_cartao IS NULL)
    ),
    CONSTRAINT lancamentos_transferencia_check CHECK (
        CASE WHEN tipo = 'TRANSFERENCIA' THEN
            id_categoria IS NULL
            AND id_cartao IS NULL
            AND CASE WHEN id_movimentacao_investimento IS NULL THEN
                    id_conta IS NOT NULL
                    AND id_conta_destino IS NOT NULL
                    AND id_conta_destino <> id_conta
                ELSE
                    num_nonnulls(id_conta, id_conta_destino) = 1
                END
        ELSE
            id_categoria IS NOT NULL
            AND id_conta_destino IS NULL
            AND id_movimentacao_investimento IS NULL
        END
    ),
    CONSTRAINT lancamentos_conta_pagamento_fatura_check CHECK (id_conta_pagamento_fatura IS NULL OR (id_cartao IS NOT NULL AND data_pagamento_fatura IS NOT NULL))
);

CREATE INDEX IF NOT EXISTS lancamentos_data_idx ON prisma.lancamentos (data DESC);

CREATE INDEX IF NOT EXISTS lancamentos_tipo_data_idx ON prisma.lancamentos (tipo, data DESC);

CREATE INDEX IF NOT EXISTS lancamentos_categoria_data_idx
    ON prisma.lancamentos (id_categoria, data DESC) WHERE id_categoria IS NOT NULL;

CREATE INDEX IF NOT EXISTS lancamentos_conta_data_idx
    ON prisma.lancamentos (id_conta, data DESC) WHERE id_conta IS NOT NULL;

CREATE INDEX IF NOT EXISTS lancamentos_cartao_data_idx
    ON prisma.lancamentos (id_cartao, data DESC) WHERE id_cartao IS NOT NULL;

CREATE INDEX IF NOT EXISTS lancamentos_conta_destino_data_idx
    ON prisma.lancamentos (id_conta_destino, data DESC) WHERE id_conta_destino IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS lancamentos_parcela_paga_idx ON prisma.lancamentos (id_parcela_paga) WHERE id_parcela_paga IS NOT NULL;

CREATE INDEX IF NOT EXISTS lancamentos_conta_pagamento_fatura_idx ON prisma.lancamentos (id_conta_pagamento_fatura, data_pagamento_fatura) WHERE id_conta_pagamento_fatura IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS lancamentos_movimentacao_investimento_idx ON prisma.lancamentos (id_movimentacao_investimento) WHERE id_movimentacao_investimento IS NOT NULL;

CREATE INDEX IF NOT EXISTS lancamentos_nao_pagos_data_idx ON prisma.lancamentos (data) WHERE situacao <> 'PAGO';

CREATE INDEX IF NOT EXISTS lancamentos_recorrente_idx ON prisma.lancamentos (id_recorrente, data) WHERE id_recorrente IS NOT NULL;

CREATE TABLE IF NOT EXISTS prisma.orcamentos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_categoria UUID NOT NULL,
    limite_mensal NUMERIC(14,2) NOT NULL,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT orcamentos_categoria_fk FOREIGN KEY (id_categoria) REFERENCES prisma.categorias(id) ON DELETE RESTRICT,
    CONSTRAINT orcamentos_limite_mensal_positivo CHECK (limite_mensal > 0),
    CONSTRAINT orcamentos_categoria_unico UNIQUE (id_categoria)
);

CREATE TABLE IF NOT EXISTS prisma.metas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome VARCHAR(120) NOT NULL,
    url VARCHAR(2048),
    url_imagem VARCHAR(2048),
    situacao VARCHAR(12) NOT NULL DEFAULT 'ACOMPANHANDO',
    observacoes TEXT,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT metas_nome_tamanho_minimo CHECK (char_length(trim(nome)) >= 2),
    CONSTRAINT metas_situacao_check CHECK (situacao IN ('ACOMPANHANDO', 'COMPRADA', 'CANCELADA')),
    CONSTRAINT metas_url_check CHECK (url IS NULL OR url ~* '^https?://'),
    CONSTRAINT metas_url_imagem_check CHECK (url_imagem IS NULL OR url_imagem ~* '^https?://')
);

CREATE INDEX IF NOT EXISTS metas_situacao_idx ON prisma.metas (situacao);

CREATE TABLE IF NOT EXISTS prisma.metas_precos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_meta UUID NOT NULL,
    data DATE NOT NULL,
    preco NUMERIC(14,2) NOT NULL,
    observacao TEXT,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT metas_precos_meta_fk FOREIGN KEY (id_meta) REFERENCES prisma.metas(id) ON DELETE CASCADE,
    CONSTRAINT metas_precos_preco_positivo CHECK (preco > 0),
    CONSTRAINT metas_precos_data_nao_futura CHECK (data <= CURRENT_DATE),
    CONSTRAINT metas_precos_sem_duplicata UNIQUE (id_meta, data, preco)
);

CREATE INDEX IF NOT EXISTS metas_precos_meta_data_idx ON prisma.metas_precos (id_meta, data);

CREATE TABLE IF NOT EXISTS prisma.preferencias_avisos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dias_antecedencia SMALLINT NOT NULL DEFAULT 15,
    percentual_limite_cartao SMALLINT NOT NULL DEFAULT 70,
    dias_lembrete_investimento SMALLINT NOT NULL DEFAULT 30,
    dias_lembrete_meta SMALLINT NOT NULL DEFAULT 30,
    data_atualizacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT preferencias_avisos_dias_antecedencia_check CHECK (dias_antecedencia IN (3, 7, 15, 30)),
    CONSTRAINT preferencias_avisos_percentual_limite_cartao_check CHECK (percentual_limite_cartao IN (70, 80, 90)),
    CONSTRAINT preferencias_avisos_dias_lembrete_investimento_check CHECK (dias_lembrete_investimento IN (15, 30, 60)),
    CONSTRAINT preferencias_avisos_dias_lembrete_meta_check CHECK (dias_lembrete_meta IN (7, 15, 30))
);

CREATE TABLE IF NOT EXISTS prisma.tipos_aviso_desligados (
    id_preferencias_avisos UUID NOT NULL,
    tipo VARCHAR(40) NOT NULL,
    CONSTRAINT tipos_aviso_desligados_pk PRIMARY KEY (id_preferencias_avisos, tipo),
    CONSTRAINT tipos_aviso_desligados_preferencias_avisos_fk FOREIGN KEY (id_preferencias_avisos) REFERENCES prisma.preferencias_avisos(id) ON DELETE CASCADE,
    CONSTRAINT tipos_aviso_desligados_tipo_check CHECK (tipo IN (
        'FATURA_VENCENDO',
        'CONTA_VENCENDO',
        'RECORRENTE_VENCENDO',
        'LANCAMENTO_AGENDADO',
        'RECEITA_PREVISTA',
        'LIMITE_CARTAO',
        'INVESTIMENTO_DESATUALIZADO',
        'ORCAMENTO_NO_LIMITE',
        'SALDO_NEGATIVO_PREVISTO',
        'META_SEM_PRECO'
    ))
);

CREATE TABLE IF NOT EXISTS prisma.leituras_avisos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    chave VARCHAR(120) NOT NULL,
    assinatura VARCHAR(200) NOT NULL,
    data_fim_adiamento DATE,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT leituras_avisos_chave_unica UNIQUE (chave)
);

CREATE TABLE IF NOT EXISTS prisma.telas_ocultas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tela VARCHAR(30) NOT NULL,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT telas_ocultas_tela_unica UNIQUE (tela),
    CONSTRAINT telas_ocultas_tela_check CHECK (tela IN (
        'LANCAMENTOS',
        'RECEITAS',
        'DESPESAS',
        'TRANSFERENCIAS',
        'CONTAS',
        'CARTOES',
        'FATURAS',
        'PARCELAMENTOS',
        'METAS',
        'ORCAMENTO',
        'PREVISAO',
        'RECORRENTES',
        'INVESTIMENTOS',
        'RELATORIOS'
    ))
);