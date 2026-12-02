# Território

Painel de projetos da Quanta Consultoria sobre o mapa do Brasil, com ficha documentada de cada projeto e um ambiente de simulação de vistoria.
Estudo independente de portfólio de **Kaike Ferreira Alves**, sem vínculo oficial com a Quanta.

**Stack:** Vue 3 + TypeScript + Vite (MapLibre GL) · Java 17 + Spring Boot 4 (JPA, Flyway, Bean Validation) · PostgreSQL 17 · Docker Compose.

## Como iniciar

```bash
docker compose up --build
```

Abra <http://localhost:8080>. A API responde em <http://localhost:8081/api/projetos>.

### Sem Docker (desenvolvimento)

```bash
# terminal 1: API com H2 em modo PostgreSQL (mesmas migrações Flyway)
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# terminal 2: front-end (encaminha /api para a porta 8081)
cd frontend && npm install && npm run dev      # http://localhost:5173
```

### Testes

```bash
cd backend && ./mvnw test     # integração em PostgreSQL real embutido (não precisa de Docker)
cd frontend && npm test       # data dd/mm/aaaa, validação do avanço, “o que mudou” e link do Google Maps
```

## Percurso de demonstração (1 minuto, no celular ou no computador)

1. **Mapa:** abra a lista (no celular, “Ver lista”) e toque em **Linha Leste do Metrô**. O mapa mostra as três estações documentadas; escolha **Estação Colégio Militar** na lista ou no próprio mapa. A câmera aproxima, destaca o ponto e abre a ficha compacta: *Linha Leste do Metrô / Estação Colégio Militar · Fortaleza, CE / [Simular vistoria] [Detalhes do local]*.
2. **Detalhes do local:** descrição, latitude e longitude com “Copiar”, precisão, fonte da posição (nó OSM), data da imagem de satélite, “Abrir no Google Maps” no ponto exato e inclinação 3D. Use “Satélite” para conferir o ponto.
3. **Nova vistoria:** “Simular vistoria” abre o formulário com projeto e estação já definidos. Escolha a etapa “Trecho A · Revestimento…”, digite 50 em **Avanço acumulado** (aparece “Anterior 42% · Previsto 60%” e “Avanço de 8 pontos percentuais”). Em **Pendências (1)**, marque a sinalização provisória como resolvida; em **Observação e fotos**, escreva o relato e anexe fotos (com prévia e remoção). Salve.
4. **Depois de salvar:** uma frase confirma o local e o avanço gravado. “Ver histórico” leva ao histórico do projeto, com a comparação completa e as fotos; “Voltar ao mapa” reabre o mapa com a estação selecionada.

Pendência que não for avaliada continua aberta. Trocar de estação no formulário (“Alterar”) troca também as pendências e as etapas sugeridas.

## Telas e rotas

| Tela | Rota | Resumo |
| --- | --- | --- |
| Mapa de projetos | `/` | O mapa ocupa a maior parte da tela; a lista compacta fica ao lado (no celular, numa folha recolhível). Item da lista, rótulo e marcador fazem a mesma seleção. Projeto com um só local vai direto a ele; com vários, mostra os pontos para escolher. A ficha compacta fica sobre o mapa e o ponto é reposicionado acima dela. |
| Ficha do projeto | `/projetos/:id` | “Simular vistoria” em destaque. Seções **Acompanhamento** (última vistoria simulada, pendências abertas, etapas, histórico, restaurar a demonstração deste projeto) e **Sobre a obra** (atuação da Quanta, marco com data da fonte, fotos com crédito quando o uso é permitido, locais documentados com coordenadas). |
| Nova vistoria | `/projetos/:id/vistoria?local=:id` | Uma coluna, também no computador. Projeto e local vêm do mapa ou do link (“Alterar” troca o local). Data em dd/mm/aaaa, etapa, avanço acumulado validado ao lado do campo, e duas seções abertas sob demanda: **Pendências (n)** do local e **Observação e fotos**. O botão Salvar fica sempre à vista no celular. |
| Simular vistoria | `/simular-vistoria` | Atalho do cabeçalho: com projeto e local escolhidos no mapa, abre a vistoria deles; senão, pede projeto **e** local. |

O avanço registrado na vistoria é o **avanço físico** (percentual executado da etapa, medido em campo), conceito separado do avanço financeiro (curva S) descrito no artigo do Bentham Obras.

Tudo o que vem da simulação é identificado como **“Vistoria simulada · Dados de demonstração”**, inclusive os indicadores do mapa. Fatos públicos ficam em “Sobre a obra”, sempre com a data e a fonte.

### Simulação por projeto

Tabelas `etapa`, `vistoria`, `pendencia`, `vistoria_pendencia` (o que cada vistoria fez com cada pendência: abriu, manteve ou resolveu) e `foto_vistoria`. A vistoria, as mudanças de pendência e as fotos são gravadas **numa única transação**; a próxima visita parte da última medição da etapa. “Restaurar demonstração” informa o projeto e age só sobre a simulação dele.

| Método | Rota da API |
| --- | --- |
| GET | `/api/projetos` (inclui locais e indicadores da simulação) · `/api/projetos/{id}` |
| GET | `/api/projetos/{id}/acompanhamento` · `/api/projetos/{id}/vistorias/{vistoriaId}` |
| POST | `/api/projetos/{id}/vistorias` (JSON, ou multipart com a parte `vistoria` em JSON e até 6 partes `fotos` JPEG/PNG/WebP de até 3 MB, reduzidas no navegador antes do envio) |
| GET | `/api/projetos/{id}/vistorias/{vistoriaId}/fotos/{fotoId}` |
| DELETE | `/api/projetos/{id}/simulacao` (restaura só este projeto) |

### Locais documentados

Município, projeto e local são informações distintas. Cada local tem a **fonte geográfica** da posição (elemento do OpenStreetMap) e um nível de precisão:

- **Local identificado**: o elemento mapeado é o próprio local (ex.: Estação Colégio Militar, nó OSM [6943941989](https://www.openstreetmap.org/node/6943941989), com Wikidata Q17854328).
- **Localização aproximada**: ponto representativo de algo extenso ou sem endereço exato na fonte (ex.: trecho da Avenida Beira Rio, Reservatório Jati).
- **Referência municipal**: só o município está confirmado (ex.: Petrolina, informada pelo portfólio da Quanta); para vincular uma vistoria a um local, o visitante escolhe um ponto documentado.

A data da imagem de satélite vem dos metadados públicos do Esri World Imagery para o ponto exato. Ela é independente da data do marco público e da data da vistoria simulada.

## Mapa

Nenhuma chave de API é necessária. A visão geral usa um mapa físico suave; ao se aproximar, a imagem de satélite entra sobre relevo 3D, e o MapLibre faz o voo entre os projetos.

| Camada | Fonte |
| --- | --- |
| Mapa físico e imagem de satélite | Esri World Physical Map e World Imagery (atribuição exibida no mapa) |
| Rótulos e divisas | OpenFreeMap / OpenMapTiles, dados © OpenStreetMap |
| Relevo | AWS Terrain Tiles (Mapzen, SRTM) |
| Limites do Ceará, Paraíba, Pernambuco e Amazonas | IBGE (malhas estaduais) |

> As bases da Esri são usadas aqui por serem abertas a consulta com atribuição, adequadas a um projeto de portfólio sem fins comerciais. Para uso comercial, troque por uma base com contrato próprio (basta editar `frontend/src/map/estilo.ts`).

## Fontes documentais

Os marcos refletem **a data da fonte** e não afirmam nada sobre o andamento atual das obras. Os cinco projetos são todos os listados na seção Bentham Obras do portfólio da Quanta: <https://quantaconsultoria.com/servicos/bentham-obras/>. O portfólio informa apenas título e local; os marcos e as fotos vêm das fontes públicas abaixo.

| Projeto | Fonte do marco | Fotografia |
| --- | --- | --- |
| **Linha Leste do Metrô** · Fortaleza/CE | [Governo do Ceará, 12/05/2025](https://www.ce.gov.br/2025/05/12/linha-leste-do-metro-de-fortaleza-tem-primeiro-tunel-concluido-apos-escavacao-de-1-734-metros/): tuneladora conclui 1.734 m do primeiro túnel, entre as estações Chico da Silva e Colégio Militar | Cobertura fotográfica do Governo do Ceará. O site informa "todos os direitos reservados", sem licença: **reutilização não confirmada**, então a ficha leva à fonte ("Ver fotografia na fonte"). |
| **Programa João Pessoa Sustentável** · João Pessoa/PB | [Prefeitura de João Pessoa (UEP), 22/07/2026](https://sites.joaopessoa.pb.gov.br/uep/2026/07/22/vistorias-dos-moradores-marcam-nova-etapa-da-entrega-dos-habitacionais-do-complexo-beira-rio/): visita de futuros moradores aos apartamentos do Complexo Beira Rio | Fotos: Rejane Negreiros e Geisyellen Tháffyne. Também "todos os direitos reservados": **reutilização não confirmada**, com link para a fonte. |
| **PROSAMIM** · Manaus/AM | [*Caminhos para planejar cidades integradas*](https://www.gov.br/cidades/pt-br/acesso-a-informacao/acoes-e-programas/desenvolvimento-urbano-e-metropolitano/projeto-cidade-presente/CaminhosParaPlanejarCidadesIntegradas.pdf#page=82) (Ministério das Cidades / GIZ, julho de 2025), p. 82: Parque Largo Mestre Chico | Fotografias aéreas "antes" e "depois", crédito original **© UGPE.AM.GOV.BR**. A p. 3 do livro permite reprodução para fins não comerciais, citando a GIZ como fonte. Enquadramento original preservado. |
| **Programa de Desenvolvimento Urbano de Polos Regionais** · Vale do Jaguaribe e Vale do Acaraú/CE (gerenciamento de programas) | [Governo do Ceará, 17/07/2016](https://www.ceara.gov.br/2016/07/17/passeio-ciclistico-marca-inauguracao-da-avenida-do-contorno-em-limoeiro-do-norte/): inauguração da Avenida do Contorno de Limoeiro do Norte (8,7 km, financiada pelo BID). Cidades-polo conforme a [Secretaria das Cidades](https://www.cidades.ce.gov.br/programa-de-desenvolvimento-urbano-de-polos-regionais-do-ceara/): Sobral, Limoeiro do Norte, Morada Nova e Russas | Fotos: Marcos Studart / Governo do Ceará. O portal informa "todos os direitos reservados": **reutilização não confirmada**, com link para a fonte. |
| **Programa de Integração do Rio São Francisco (PISF)** · Petrolina/PE (gerenciamento de programas) | [Ministério da Integração e do Desenvolvimento Regional, 26/06/2020](https://www.gov.br/mdr/pt-br/noticias/presidente-jair-bolsonaro-aciona-comporta-e-aguas-do-projeto-sao-francisco-chegam-ao-ceara): águas do Eixo Norte chegam ao Ceará pelo Reservatório Jati | Vista aérea do canal, de Alan Santos/PR (Palácio do Planalto), **CC BY 2.0**, via [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:2020-06-25_Chegada_das_%C3%A1guas_do_Rio_S%C3%A3o_Francisco_ao_Cear%C3%A1_-_05.jpg). Exibida com recorte, que a licença permite, e com crédito. |

Para exibir uma fotografia que hoje aponta para a fonte, obtenha a autorização do titular, coloque o arquivo em `frontend/public/media/` e crie uma migração Flyway que preencha `arquivo`, `largura`, `altura` e `reutilizacao_confirmada = true` em `foto_documental`.

## Estrutura

```
backend/    API Spring Boot (pacotes projeto, simulacao, web) + migrações em src/main/resources/db/migration
frontend/   Vue 3 + TypeScript (views, components, map, lib, api)
assets/     Logo original fornecida
docker-compose.yml
```
