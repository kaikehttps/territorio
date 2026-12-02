-- Três projetos do portfólio de Supervisão de Obras da Quanta (https://quantaconsultoria.com/servicos/bentham-obras/).
-- Cada marco traz a data da fonte e não afirma nada sobre o andamento atual da obra.

insert into projeto (
    id, ordem, nome, municipio, uf, area_atuacao, contratante, atuacao_quanta,
    destaque_titulo, destaque_texto,
    latitude, longitude, camera_latitude, camera_longitude, camera_zoom, camera_pitch, camera_bearing,
    marco_titulo, marco_texto, marco_data, marco_periodo,
    fonte_nome, fonte_url, portfolio_url
) values
(
    'linha-leste-metro', 1, 'Linha Leste do Metrô', 'Fortaleza', 'CE', 'Supervisão de obras',
    'Secretaria da Infraestrutura do Estado do Ceará (Seinfra)',
    'Supervisão de obras da implantação da Linha Leste do Metrô de Fortaleza, para a Secretaria da Infraestrutura do Estado do Ceará (Seinfra).',
    'Sobre a obra',
    'Segundo o Governo do Ceará, a Linha Leste terá 7,3 km de extensão e cinco estações, e será a primeira linha de metrô totalmente subterrânea do Nordeste.',
    -3.72917, -38.51777, -3.7248, -38.5268, 13.6, 58, -18,
    'Primeiro túnel concluído',
    'Em 12/05/2025, a tuneladora concluiu a escavação de 1.734 metros do primeiro túnel, entre as estações Chico da Silva e Colégio Militar.',
    date '2025-05-12', null,
    'Governo do Estado do Ceará, 12/05/2025',
    'https://www.ce.gov.br/2025/05/12/linha-leste-do-metro-de-fortaleza-tem-primeiro-tunel-concluido-apos-escavacao-de-1-734-metros/',
    'https://quantaconsultoria.com/servicos/bentham-obras/'
),
(
    'joao-pessoa-sustentavel', 2, 'Programa João Pessoa Sustentável', 'João Pessoa', 'PB', 'Supervisão de obras',
    'Prefeitura Municipal de João Pessoa',
    'Supervisão de obras do Programa João Pessoa Sustentável, da Prefeitura Municipal de João Pessoa.',
    'Complexo Beira Rio',
    'Iniciativa do programa. A Prefeitura informa a construção de 747 apartamentos na Avenida Beira Rio para moradores das oito comunidades do Complexo Beira Rio, além de um edifício com 32 unidades na comunidade Santa Clara.',
    -7.1257, -34.8655, -7.1257, -34.8655, 14.4, 55, 14,
    'Visita aos apartamentos concluídos',
    'Em 22/07/2026, futuros moradores visitaram o terreno 3, na Avenida Beira Rio, e conheceram de perto os apartamentos já concluídos. Foi a primeira de quatro etapas de visitas guiadas antes da entrega oficial.',
    date '2026-07-22', null,
    'Prefeitura de João Pessoa (UEP), 22/07/2026',
    'https://sites.joaopessoa.pb.gov.br/uep/2026/07/22/vistorias-dos-moradores-marcam-nova-etapa-da-entrega-dos-habitacionais-do-complexo-beira-rio/',
    'https://quantaconsultoria.com/servicos/bentham-obras/'
),
(
    'prosamim', 3, 'Programa Social e Ambiental dos Igarapés de Manaus (PROSAMIM)', 'Manaus', 'AM', 'Supervisão de obras',
    'Unidade de Gerenciamento do Programa Social e Ambiental dos Igarapés de Manaus (UGPI)',
    'Supervisão de obras do Programa Social e Ambiental dos Igarapés de Manaus (PROSAMIM), para a unidade de gerenciamento do programa.',
    'Parque Largo Mestre Chico',
    'Exemplo de intervenção do programa. A publicação de julho de 2025 descreve o PROSAMIM como projeto de urbanização de 80 ha, iniciado em 2003, de escala média.',
    -3.13381, -60.01046, -3.13381, -60.01046, 15.2, 55, 24,
    'Parque Largo Mestre Chico, antes e depois',
    'Em publicação de julho de 2025, o Ministério das Cidades e a GIZ apresentam o PROSAMIM como projeto referencial e mostram, em fotografias aéreas, o Parque Largo Mestre Chico antes e depois da intervenção.',
    null, 'julho de 2025',
    'Caminhos para planejar cidades integradas (Ministério das Cidades / GIZ, julho de 2025), p. 82',
    'https://www.gov.br/cidades/pt-br/acesso-a-informacao/acoes-e-programas/desenvolvimento-urbano-e-metropolitano/projeto-cidade-presente/CaminhosParaPlanejarCidadesIntegradas.pdf#page=82',
    'https://quantaconsultoria.com/servicos/bentham-obras/'
);

-- Fotografias. Onde a reutilização não está confirmada, "arquivo" é nulo e a interface oferece "Ver fotografia na fonte".
insert into foto_documental (
    projeto_id, papel, ordem, arquivo, largura, altura, reutilizacao_confirmada, base_reutilizacao,
    texto_alternativo, legenda, credito, data_registro, fonte_nome, fonte_url
) values
(
    'linha-leste-metro', 'PRINCIPAL', 1, null, null, null, false,
    'O portal do Governo do Ceará exibe "todos os direitos reservados" e não declara licença de reutilização para as fotografias.',
    'Cabeça de corte da tuneladora rompendo a parede da futura estação Colégio Militar, com bandeiras do Brasil e da Espanha.',
    'A cabeça de corte da tuneladora TBM 02 rompe a parede diafragma da futura estação Colégio Militar, em 12/05/2025, concluindo a escavação do primeiro túnel da Linha Leste.',
    'Cobertura fotográfica do Governo do Estado do Ceará (a fonte não informa o autor da foto)',
    date '2025-05-12',
    'Governo do Estado do Ceará, 12/05/2025',
    'https://www.ce.gov.br/2025/05/12/linha-leste-do-metro-de-fortaleza-tem-primeiro-tunel-concluido-apos-escavacao-de-1-734-metros/'
),
(
    'joao-pessoa-sustentavel', 'PRINCIPAL', 1, null, null, null, false,
    'O site da UEP de João Pessoa exibe "todos os direitos reservados" e não declara licença de reutilização para as fotografias.',
    'Grupo de futuros moradores, de capacete e colete de segurança, diante de um bloco de apartamentos do Complexo Beira Rio.',
    'Futuros moradores dos habitacionais visitam os apartamentos concluídos no terreno 3 do Complexo Beira Rio, em 22/07/2026. Fonte: Prefeitura de João Pessoa.',
    'Fotos: Rejane Negreiros e Geisyellen Tháffyne, Prefeitura de João Pessoa',
    date '2026-07-22',
    'Prefeitura de João Pessoa (UEP), 22/07/2026',
    'https://sites.joaopessoa.pb.gov.br/uep/2026/07/22/vistorias-dos-moradores-marcam-nova-etapa-da-entrega-dos-habitacionais-do-complexo-beira-rio/'
),
(
    'prosamim', 'ANTES', 1, '/media/manaus-largo-mestre-chico-antes.png', 628, 361, true,
    'A publicação permite reprodução para fins não comerciais, desde que a GIZ seja citada como fonte (informações legais, p. 3).',
    'Fotografia aérea do Parque Largo Mestre Chico, em Manaus, antes da intervenção: casas sobre o igarapé e uma ponte atravessando a área.',
    'Parque Largo Mestre Chico, em Manaus (AM), antes da intervenção do PROSAMIM.',
    '© UGPE.AM.GOV.BR (UGPE-AM). Publicação: Ministério das Cidades / GIZ',
    null,
    'Caminhos para planejar cidades integradas (Ministério das Cidades / GIZ, julho de 2025), p. 82',
    'https://www.gov.br/cidades/pt-br/acesso-a-informacao/acoes-e-programas/desenvolvimento-urbano-e-metropolitano/projeto-cidade-presente/CaminhosParaPlanejarCidadesIntegradas.pdf#page=82'
),
(
    'prosamim', 'DEPOIS', 2, '/media/manaus-largo-mestre-chico-depois.png', 891, 501, true,
    'A publicação permite reprodução para fins não comerciais, desde que a GIZ seja citada como fonte (informações legais, p. 3).',
    'Fotografia aérea do Parque Largo Mestre Chico, em Manaus, depois da intervenção: canal urbanizado, passeios, quadras e áreas verdes.',
    'Parque Largo Mestre Chico, em Manaus (AM), depois da intervenção do PROSAMIM.',
    '© UGPE.AM.GOV.BR (UGPE-AM). Publicação: Ministério das Cidades / GIZ',
    null,
    'Caminhos para planejar cidades integradas (Ministério das Cidades / GIZ, julho de 2025), p. 82',
    'https://www.gov.br/cidades/pt-br/acesso-a-informacao/acoes-e-programas/desenvolvimento-urbano-e-metropolitano/projeto-cidade-presente/CaminhosParaPlanejarCidadesIntegradas.pdf#page=82'
);
