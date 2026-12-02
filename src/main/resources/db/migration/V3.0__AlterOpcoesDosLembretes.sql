UPDATE prisma.preferencias_avisos SET dias_lembrete_investimento = 60 WHERE dias_lembrete_investimento > 60;

UPDATE prisma.preferencias_avisos SET dias_lembrete_meta = 30 WHERE dias_lembrete_meta > 30;

ALTER TABLE prisma.preferencias_avisos DROP CONSTRAINT IF EXISTS preferencias_avisos_dias_lembrete_investimento_check;

ALTER TABLE prisma.preferencias_avisos ADD CONSTRAINT preferencias_avisos_dias_lembrete_investimento_check CHECK (dias_lembrete_investimento IN (15, 30, 60));

ALTER TABLE prisma.preferencias_avisos DROP CONSTRAINT IF EXISTS preferencias_avisos_dias_lembrete_meta_check;

ALTER TABLE prisma.preferencias_avisos ADD CONSTRAINT preferencias_avisos_dias_lembrete_meta_check CHECK (dias_lembrete_meta IN (7, 15, 30));