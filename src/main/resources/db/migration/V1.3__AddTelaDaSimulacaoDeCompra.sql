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
    'ORCAMENTO',
    'PREVISAO',
    'SIMULACAO_COMPRA',
    'RECORRENTES',
    'INVESTIMENTOS',
    'RELATORIOS'
));