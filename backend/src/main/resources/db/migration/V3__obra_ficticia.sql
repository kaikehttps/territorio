-- Cenário de demonstração. A obra e as vistorias abaixo são FICTÍCIAS e não se relacionam
-- a nenhum projeto real do portfólio.

insert into obra_simulada (id, nome, municipio, uf, area, aviso, avanco_previsto)
values ('drenagem-urbana-quixada', 'Drenagem urbana', 'Quixadá', 'CE', 'Saneamento', 'Obra fictícia para demonstração', 60);

-- Vistoria inicial do cenário: avanço realizado de 42% (18 pontos percentuais abaixo do previsto).
insert into vistoria_simulada (
    obra_id, data_vistoria, avanco_medido, avanco_anterior, diferenca_previsto, observacao, inicial, registrada_em
) values (
    'drenagem-urbana-quixada', date '2026-11-27', 42, 0, -18,
    'Assentamento de tubulação em andamento.', true, timestamp with time zone '2026-11-27 12:00:00+00'
);
