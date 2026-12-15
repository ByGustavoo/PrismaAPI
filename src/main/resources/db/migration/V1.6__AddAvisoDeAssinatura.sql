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
    'META_SEM_PRECO',
    'ASSINATURA_MAIS_CARA'
));
