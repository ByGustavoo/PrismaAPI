ALTER TABLE prisma.telas_ocultas DROP CONSTRAINT telas_ocultas_tela_check;

ALTER TABLE prisma.telas_ocultas ADD CONSTRAINT telas_ocultas_tela_check CHECK (tela IN (
    'LANCAMENTOS',
    'RECEITAS',
    'DESPESAS',
    'TRANSFERENCIAS',
    'CONTAS',
    'CARTOES',
    'FATURAS',
    'PARCELAMENTOS',
    'METAS',
    'AGENDA',
    'ORCAMENTO',
    'PREVISAO',
    'SIMULACAO_COMPRA',
    'RECORRENTES',
    'INVESTIMENTOS',
    'RELATORIOS'
));

ALTER TABLE prisma.tipos_aviso_desligados DROP CONSTRAINT tipos_aviso_desligados_tipo_check;

ALTER TABLE prisma.tipos_aviso_desligados ADD CONSTRAINT tipos_aviso_desligados_tipo_check CHECK (tipo IN (
    'FATURA_VENCENDO',
    'CONTA_VENCENDO',
    'RECORRENTE_VENCENDO',
    'LANCAMENTO_AGENDADO',
    'RECEITA_PREVISTA',
    'LIMITE_CARTAO',
    'INVESTIMENTO_DESATUALIZADO',
    'ORCAMENTO_NO_LIMITE',
    'DIA_NEGATIVO_PREVISTO',
    'SALDO_NEGATIVO_PREVISTO',
    'META_SEM_PRECO'
));