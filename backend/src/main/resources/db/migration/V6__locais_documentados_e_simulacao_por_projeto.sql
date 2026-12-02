-- V6: (1) locais documentados com fonte geográfica e nível de precisão;
--     (2) simulação de vistoria vinculada a cada projeto (etapas, vistorias, pendências),
--         substituindo a obra fixa de Quixadá.
-- Tudo o que é simulação fica em tabelas próprias e é identificado como dado de demonstração na interface.

-- ---------------------------------------------------------------------------------------------
-- 1. Locais documentados
-- ---------------------------------------------------------------------------------------------
-- Os pontos antigos eram só centros de município; o cadastro é refeito com fonte geográfica por ponto.
delete from projeto_local;

alter table projeto_local add column codigo varchar(80) not null;
alter table projeto_local add column tipo varchar(20) not null;
alter table projeto_local add column precisao varchar(12) not null;
alter table projeto_local add column municipio varchar(80) not null;
alter table projeto_local add column uf varchar(2) not null;
alter table projeto_local add column fonte_nome varchar(240) not null;
alter table projeto_local add column fonte_url varchar(600) not null;
alter table projeto_local add column zoom double precision not null;
alter table projeto_local add column principal boolean not null default false;
alter table projeto_local add constraint uq_local_codigo unique (projeto_id, codigo);
alter table projeto_local add constraint ck_local_precisao check (precisao in ('EXATA', 'APROXIMADA', 'MUNICIPAL'));

-- EXATA: o elemento mapeado é o próprio local (nó de estação, edificação, área do parque/canteiro).
-- APROXIMADA: ponto representativo de algo extenso ou sem endereço exato na fonte (trecho de via, reservatório).
-- MUNICIPAL: só o município está confirmado; a vistoria pede um ponto documentado.
insert into projeto_local (projeto_id, ordem, codigo, nome, descricao, tipo, precisao, municipio, uf, latitude, longitude, zoom, principal, fonte_nome, fonte_url) values
    ('linha-leste-metro', 1, 'estacao-colegio-militar', 'Estação Colégio Militar',
     'Futura estação onde a tuneladora concluiu o primeiro túnel, segundo o marco de 12/05/2025.',
     'ESTACAO', 'EXATA', 'Fortaleza', 'CE', -3.73008, -38.51771, 16.4, true,
     'OpenStreetMap · nó 6943941989 (estação proposta; Wikidata Q17854328)', 'https://www.openstreetmap.org/node/6943941989'),
    ('linha-leste-metro', 2, 'estacao-chico-da-silva', 'Estação Chico da Silva',
     'Extremidade oeste do primeiro túnel citado no marco de 12/05/2025.',
     'ESTACAO', 'EXATA', 'Fortaleza', 'CE', -3.72013, -38.53527, 16.4, false,
     'OpenStreetMap · nó 6992473950 (estação de metrô)', 'https://www.openstreetmap.org/node/6992473950'),
    ('linha-leste-metro', 3, 'estacao-nunes-valente', 'Estação Nunes Valente (canteiro)',
     'Área de obra da futura estação Nunes Valente.',
     'CANTEIRO', 'EXATA', 'Fortaleza', 'CE', -3.73459, -38.50267, 16.4, false,
     'OpenStreetMap · área 738322155 (canteiro de estação; centro da área)', 'https://www.openstreetmap.org/way/738322155'),

    ('joao-pessoa-sustentavel', 1, 'avenida-beira-rio', 'Avenida Beira Rio · bairro Torre',
     'A fonte da visita cita o terreno 3 na Avenida Beira Rio, sem endereço exato; o ponto marca a avenida.',
     'VIA', 'APROXIMADA', 'João Pessoa', 'PB', -7.12568, -34.86548, 15.4, true,
     'OpenStreetMap · via 47279691 (Av. Min. José Américo de Almeida, nome alternativo Avenida Beira-Rio)', 'https://www.openstreetmap.org/way/47279691'),
    ('joao-pessoa-sustentavel', 2, 'vila-padre-hildon', 'Comunidade Padre Hildon',
     'Uma das comunidades do Complexo Beira Rio citadas pela Prefeitura.',
     'COMUNIDADE', 'APROXIMADA', 'João Pessoa', 'PB', -7.13033, -34.85440, 16.0, false,
     'OpenStreetMap · área 227878465 (Vila Padre Hildon; centro da área)', 'https://www.openstreetmap.org/way/227878465'),

    ('prosamim', 1, 'parque-largo-mestre-chico', 'Parque Largo Mestre Chico',
     'Intervenção do PROSAMIM mostrada nas fotografias de antes e depois.',
     'PARQUE', 'EXATA', 'Manaus', 'AM', -3.13374, -60.01019, 16.6, true,
     'OpenStreetMap · área 498330319 (parque; centro da área)', 'https://www.openstreetmap.org/way/498330319'),
    ('prosamim', 2, 'rua-do-prosamim-mestre-chico', 'Rua do Prosamim Mestre Chico',
     'Via que acompanha o igarapé ao norte do parque.',
     'VIA', 'APROXIMADA', 'Manaus', 'AM', -3.13004, -60.00970, 16.4, false,
     'OpenStreetMap · via 498330314', 'https://www.openstreetmap.org/way/498330314'),

    ('polos-regionais-ceara', 1, 'avenida-do-contorno', 'Avenida do Contorno · Limoeiro do Norte',
     'Via de 8,7 km inaugurada em 17/07/2016; o ponto marca um trecho da avenida.',
     'VIA', 'APROXIMADA', 'Limoeiro do Norte', 'CE', -5.13310, -38.07860, 15.0, true,
     'OpenStreetMap · via 495271526 (Av. Evaldo Holanda Maia, nome alternativo Avenida do Contorno, CE-377)', 'https://www.openstreetmap.org/way/495271526'),
    ('polos-regionais-ceara', 2, 'morada-nova', 'Morada Nova', 'Cidade-polo do Vale do Jaguaribe.',
     'MUNICIPIO', 'MUNICIPAL', 'Morada Nova', 'CE', -5.10767, -38.37279, 12.0, false,
     'OpenStreetMap (Nominatim) · centro do município', 'https://www.openstreetmap.org/?mlat=-5.10767&mlon=-38.37279#map=12/-5.10767/-38.37279'),
    ('polos-regionais-ceara', 3, 'russas', 'Russas', 'Cidade-polo do Vale do Jaguaribe.',
     'MUNICIPIO', 'MUNICIPAL', 'Russas', 'CE', -4.93543, -37.97838, 12.0, false,
     'OpenStreetMap (Nominatim) · centro do município', 'https://www.openstreetmap.org/?mlat=-4.93543&mlon=-37.97838#map=12/-4.93543/-37.97838'),
    ('polos-regionais-ceara', 4, 'sobral', 'Sobral', 'Cidade-polo do Vale do Acaraú.',
     'MUNICIPIO', 'MUNICIPAL', 'Sobral', 'CE', -3.68394, -40.35625, 12.0, false,
     'OpenStreetMap (Nominatim) · centro do município', 'https://www.openstreetmap.org/?mlat=-3.68394&mlon=-40.35625#map=12/-3.68394/-40.35625'),

    ('pisf', 1, 'petrolina', 'Petrolina',
     'Local informado pelo portfólio da Quanta. Só o município está confirmado; escolha um ponto documentado para vincular a vistoria.',
     'MUNICIPIO', 'MUNICIPAL', 'Petrolina', 'PE', -9.38173, -40.49689, 12.0, true,
     'Portfólio da Quanta · centro do município pelo OpenStreetMap (Nominatim)', 'https://www.openstreetmap.org/?mlat=-9.38173&mlon=-40.49689#map=12/-9.38173/-40.49689'),
    ('pisf', 2, 'reservatorio-jati', 'Reservatório Jati',
     'Primeiro reservatório do Eixo Norte em território cearense, citado no marco de 26/06/2020.',
     'RESERVATORIO', 'APROXIMADA', 'Jati', 'CE', -7.70753, -39.01125, 13.8, false,
     'OpenStreetMap · área 518597842 (reservatório; centro da área)', 'https://www.openstreetmap.org/way/518597842'),
    ('pisf', 3, 'tunel-milagres-jati', 'Túnel Milagres-Jati',
     'Túnel do Eixo Norte entre Pernambuco e o Ceará, citado no marco de 26/06/2020.',
     'ESTRUTURA', 'APROXIMADA', 'Salgueiro', 'PE', -7.83200, -39.05776, 14.2, false,
     'OpenStreetMap · via 625837770 (Túnel Milagres-Jati; ponto central do traçado)', 'https://www.openstreetmap.org/way/625837770'),
    ('pisf', 4, 'ebi-1-cabrobo', 'Estação de Bombeamento EBI-1',
     'Primeira estação de bombeamento do Eixo Norte.',
     'ESTRUTURA', 'EXATA', 'Cabrobó', 'PE', -8.52649, -39.46001, 16.6, false,
     'OpenStreetMap · edificação 554275159 (EBI-1)', 'https://www.openstreetmap.org/way/554275159');

-- O marcador de cada projeto fica no seu local principal.
update projeto set latitude = -3.73008, longitude = -38.51771 where id = 'linha-leste-metro';
update projeto set latitude = -7.12568, longitude = -34.86548 where id = 'joao-pessoa-sustentavel';
update projeto set latitude = -3.13374, longitude = -60.01019 where id = 'prosamim';
update projeto set latitude = -5.13310, longitude = -38.07860 where id = 'polos-regionais-ceara';

-- ---------------------------------------------------------------------------------------------
-- 2. Simulação por projeto (substitui a obra fixa de Quixadá)
-- ---------------------------------------------------------------------------------------------
drop table vistoria_simulada;
drop table obra_simulada;

create table etapa (
    id               varchar(80)  primary key,
    projeto_id       varchar(60)  not null references projeto (id),
    local_id         bigint       references projeto_local (id),
    ordem            integer      not null,
    nome             varchar(140) not null,
    avanco_previsto  integer      not null,
    constraint ck_etapa_previsto check (avanco_previsto between 0 and 100)
);

create table vistoria (
    id                 bigint                   generated by default as identity primary key,
    projeto_id         varchar(60)              not null references projeto (id),
    local_id           bigint                   references projeto_local (id),
    etapa_id           varchar(80)              not null references etapa (id),
    data_vistoria      date                     not null,
    avanco_anterior    integer                  not null,
    avanco_medido      integer                  not null,
    avanco_previsto    integer                  not null,
    observacao         varchar(500),
    inicial            boolean                  not null default false,
    registrada_em      timestamp with time zone not null,
    constraint ck_vistoria_medido check (avanco_medido between 0 and 100)
);

create index ix_vistoria_projeto on vistoria (projeto_id, registrada_em);
create index ix_vistoria_etapa on vistoria (etapa_id, registrada_em);

create table pendencia (
    id                        bigint        generated by default as identity primary key,
    projeto_id                varchar(60)   not null references projeto (id),
    local_id                  bigint        references projeto_local (id),
    titulo                    varchar(120)  not null,
    descricao                 varchar(300),
    situacao                  varchar(10)   not null,
    inicial                   boolean       not null default false,
    aberta_em                 date          not null,
    aberta_na_vistoria_id     bigint        references vistoria (id),
    resolvida_na_vistoria_id  bigint        references vistoria (id),
    resolucao                 varchar(240),
    constraint ck_pendencia_situacao check (situacao in ('ABERTA', 'RESOLVIDA'))
);

create index ix_pendencia_projeto on pendencia (projeto_id, situacao);

-- O que cada vistoria fez com cada pendência: abriu, manteve ou resolveu.
create table vistoria_pendencia (
    id            bigint       generated by default as identity primary key,
    vistoria_id   bigint       not null references vistoria (id),
    pendencia_id  bigint       not null references pendencia (id),
    acao          varchar(10)  not null,
    nota          varchar(240),
    constraint ck_vp_acao check (acao in ('ABERTA', 'MANTIDA', 'RESOLVIDA'))
);

-- ---------------------------------------------------------------------------------------------
-- 3. Cenário de demonstração de cada projeto (FICTÍCIO)
-- ---------------------------------------------------------------------------------------------
insert into etapa (id, projeto_id, local_id, ordem, nome, avanco_previsto) values
    ('ll-trecho-a-revestimento', 'linha-leste-metro', (select id from projeto_local where codigo = 'estacao-colegio-militar'), 1, 'Trecho A · Revestimento e acabamentos do túnel', 60),
    ('ll-colegio-militar-estrutura', 'linha-leste-metro', (select id from projeto_local where codigo = 'estacao-colegio-militar'), 2, 'Estação Colégio Militar · Estrutura da estação', 45),
    ('ll-nunes-valente-escavacao', 'linha-leste-metro', (select id from projeto_local where codigo = 'estacao-nunes-valente'), 3, 'Estação Nunes Valente · Escavação', 35),
    ('jp-terreno3-acabamento', 'joao-pessoa-sustentavel', (select id from projeto_local where codigo = 'avenida-beira-rio'), 1, 'Terreno 3 · Acabamento dos apartamentos', 92),
    ('jp-terreno3-urbanizacao', 'joao-pessoa-sustentavel', (select id from projeto_local where codigo = 'avenida-beira-rio'), 2, 'Terreno 3 · Urbanização e calçadas', 70),
    ('pm-paisagismo', 'prosamim', (select id from projeto_local where codigo = 'parque-largo-mestre-chico'), 1, 'Parque Largo Mestre Chico · Paisagismo e plantio', 80),
    ('pm-iluminacao', 'prosamim', (select id from projeto_local where codigo = 'parque-largo-mestre-chico'), 2, 'Passeio do igarapé · Iluminação', 65),
    ('pr-arborizacao', 'polos-regionais-ceara', (select id from projeto_local where codigo = 'avenida-do-contorno'), 1, 'Avenida do Contorno · Arborização do canteiro central', 50),
    ('pr-sinalizacao', 'polos-regionais-ceara', (select id from projeto_local where codigo = 'avenida-do-contorno'), 2, 'Avenida do Contorno · Sinalização horizontal', 80),
    ('pisf-jati-taludes', 'pisf', (select id from projeto_local where codigo = 'reservatorio-jati'), 1, 'Reservatório Jati · Recuperação de taludes', 70),
    ('pisf-ebi1-bombas', 'pisf', (select id from projeto_local where codigo = 'ebi-1-cabrobo'), 2, 'EBI-1 · Manutenção das bombas', 60);

-- Medição de partida de cada etapa (vistoria inicial do cenário).
insert into vistoria (projeto_id, local_id, etapa_id, data_vistoria, avanco_anterior, avanco_medido, avanco_previsto, observacao, inicial, registrada_em) values
    ('linha-leste-metro', (select id from projeto_local where codigo = 'estacao-colegio-militar'), 'll-trecho-a-revestimento', date '2026-11-24', 0, 42, 60,
     'Aduelas do trecho A conferidas; acabamento das juntas em andamento.', true, timestamp with time zone '2026-11-24 13:00:00+00'),
    ('linha-leste-metro', (select id from projeto_local where codigo = 'estacao-colegio-militar'), 'll-colegio-militar-estrutura', date '2026-11-24', 0, 38, 45,
     'Lajes do nível de plataforma concretadas.', true, timestamp with time zone '2026-11-24 13:05:00+00'),
    ('linha-leste-metro', (select id from projeto_local where codigo = 'estacao-nunes-valente'), 'll-nunes-valente-escavacao', date '2026-11-18', 0, 27, 35,
     'Paredes diafragma concluídas no lado norte do canteiro.', true, timestamp with time zone '2026-11-18 13:00:00+00'),
    ('joao-pessoa-sustentavel', (select id from projeto_local where codigo = 'avenida-beira-rio'), 'jp-terreno3-acabamento', date '2026-11-20', 0, 85, 92,
     'Pintura interna concluída nos blocos A e B.', true, timestamp with time zone '2026-11-20 13:00:00+00'),
    ('joao-pessoa-sustentavel', (select id from projeto_local where codigo = 'avenida-beira-rio'), 'jp-terreno3-urbanizacao', date '2026-11-20', 0, 58, 70,
     'Calçadas acessíveis executadas na frente do bloco A.', true, timestamp with time zone '2026-11-20 13:05:00+00'),
    ('prosamim', (select id from projeto_local where codigo = 'parque-largo-mestre-chico'), 'pm-paisagismo', date '2026-11-19', 0, 71, 80,
     'Plantio de mudas concluído no canteiro oeste.', true, timestamp with time zone '2026-11-19 13:00:00+00'),
    ('prosamim', (select id from projeto_local where codigo = 'parque-largo-mestre-chico'), 'pm-iluminacao', date '2026-11-19', 0, 52, 65,
     'Postes instalados na margem leste; ligação elétrica pendente.', true, timestamp with time zone '2026-11-19 13:05:00+00'),
    ('polos-regionais-ceara', (select id from projeto_local where codigo = 'avenida-do-contorno'), 'pr-arborizacao', date '2026-11-12', 0, 34, 50,
     'Covas abertas no primeiro quilômetro do canteiro central.', true, timestamp with time zone '2026-11-12 13:00:00+00'),
    ('polos-regionais-ceara', (select id from projeto_local where codigo = 'avenida-do-contorno'), 'pr-sinalizacao', date '2026-11-12', 0, 66, 80,
     'Faixas de pedestre repintadas junto às paradas de ônibus.', true, timestamp with time zone '2026-11-12 13:05:00+00'),
    ('pisf', (select id from projeto_local where codigo = 'reservatorio-jati'), 'pisf-jati-taludes', date '2026-11-16', 0, 55, 70,
     'Proteção com enrocamento concluída no talude sul.', true, timestamp with time zone '2026-11-16 13:00:00+00'),
    ('pisf', (select id from projeto_local where codigo = 'ebi-1-cabrobo'), 'pisf-ebi1-bombas', date '2026-11-16', 0, 48, 60,
     'Revisão do conjunto motobomba 1 concluída.', true, timestamp with time zone '2026-11-16 13:05:00+00');

-- Uma pendência fictícia por projeto, para a próxima visita conferir.
insert into pendencia (projeto_id, local_id, titulo, descricao, situacao, inicial, aberta_em) values
    ('linha-leste-metro', (select id from projeto_local where codigo = 'estacao-colegio-militar'),
     'Trecho A · Sinalização provisória', 'Na última vistoria, ficou pendente conferir a reposição da placa de acesso.', 'ABERTA', true, date '2026-11-24'),
    ('joao-pessoa-sustentavel', (select id from projeto_local where codigo = 'avenida-beira-rio'),
     'Bloco B · Guarda-corpo da escada', 'Na última vistoria, ficou pendente conferir a fixação do guarda-corpo da escada do bloco B.', 'ABERTA', true, date '2026-11-20'),
    ('prosamim', (select id from projeto_local where codigo = 'parque-largo-mestre-chico'),
     'Passeio do igarapé · Luminárias apagadas', 'Na última vistoria, ficou pendente conferir três luminárias apagadas na margem leste.', 'ABERTA', true, date '2026-11-19'),
    ('polos-regionais-ceara', (select id from projeto_local where codigo = 'avenida-do-contorno'),
     'Ciclovia · Faixa apagada no acesso à CE-377', 'Na última vistoria, ficou pendente conferir a repintura da faixa da ciclovia no acesso à CE-377.', 'ABERTA', true, date '2026-11-12'),
    ('pisf', (select id from projeto_local where codigo = 'reservatorio-jati'),
     'Reservatório Jati · Cerca de proteção', 'Na última vistoria, ficou pendente conferir o trecho de cerca rompido na margem norte.', 'ABERTA', true, date '2026-11-16');
