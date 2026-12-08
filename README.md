<h1 align="center">Território</h1>

<p align="center">
  <strong>Os projetos de obras da Quanta Consultoria no mapa, com ficha documentada<br>e uma vistoria de campo simulada que cabe no celular.</strong>
</p>

<p align="center">
  <a href="https://drive.google.com/drive/folders/1J4mc0VRflETL4d3eMTtcmkBTOK7fI7uU?hl=pt-br">
    <img alt="Assistir à demonstração no Google Drive" src="https://img.shields.io/badge/▶_Assistir_à_demonstração-Google_Drive-4285F4?style=for-the-badge&logo=googledrive&logoColor=white">
  </a>
  <br>
  <sub>Vídeo do mapa à vistoria, hospedado no Google Drive</sub>
</p>

<p align="center">
  <img alt="Java 17" src="https://img.shields.io/badge/Java-17-b07219?style=flat-square">
  <img alt="Spring Boot 4" src="https://img.shields.io/badge/Spring_Boot-4.2-6db33f?style=flat-square">
  <img alt="Vue 3" src="https://img.shields.io/badge/Vue-3.5-42b883?style=flat-square">
  <img alt="TypeScript" src="https://img.shields.io/badge/TypeScript-5.9-3178c6?style=flat-square">
  <img alt="MapLibre GL" src="https://img.shields.io/badge/MapLibre_GL-6-396cb2?style=flat-square">
  <img alt="PostgreSQL 17" src="https://img.shields.io/badge/PostgreSQL-17-336791?style=flat-square">
  <img alt="Docker Compose" src="https://img.shields.io/badge/Docker-Compose-2496ed?style=flat-square">
</p>

<p align="center">
  <img src="docs/imagens/03-ficha-do-local.png" alt="Mapa em satélite com a Estação Colégio Militar selecionada e a ficha do local aberta, mostrando coordenadas, fonte da localização e data da imagem" width="900">
</p>

<p align="center"><sub>Estudo independente de portfólio de <strong>Kaike Ferreira Alves</strong>, sem vínculo oficial com a Quanta Consultoria.</sub></p>

---

## Sumário

- [O que é](#o-que-é)
- [Rodando em 1 minuto](#rodando-em-1-minuto)
- [Tutorial: da obra no mapa à vistoria salva](#tutorial-da-obra-no-mapa-à-vistoria-salva)
- [Idiomas e modo escuro](#idiomas-e-modo-escuro)
- [Como foi pensado](#como-foi-pensado)
- [Arquitetura](#arquitetura)
- [API](#api)
- [Testes](#testes)
- [Mapa e dados geográficos](#mapa-e-dados-geográficos)
- [Fontes documentais](#fontes-documentais)
- [Estrutura do repositório](#estrutura-do-repositório)

---

## O que é

O **Território** reúne em um mapa os cinco projetos da linha **Bentham Obras** do portfólio da Quanta, de Fortaleza a Manaus. Para cada projeto, ele faz três coisas:

| | |
| --- | --- |
| 🗺️ **Localiza** | O mapa vai do Brasil inteiro até o ponto exato da obra (uma estação de metrô, um parque, um reservatório), com imagem de satélite, relevo 3D, coordenadas copiáveis e a fonte de cada posição. |
| 📄 **Documenta** | A ficha do projeto traz a atuação da Quanta e um marco público, sempre com a data e o link da fonte, e nunca afirma o andamento atual da obra. |
| 📋 **Simula a vistoria** | Uma visita de campo registrada pelo celular: etapa, avanço físico, pendências que passam de uma visita para outra, observação e fotos. Tudo gravado no banco e marcado como **Vistoria simulada · Dados de demonstração**. |

O foco é que **uma pessoa consiga achar a obra e registrar uma visita pelo celular, mesmo na primeira vez que usa o sistema**. A interface fala português, inglês e espanhol, com modo claro e escuro.

---

## Rodando em 1 minuto

**Pré-requisito:** Docker com Docker Compose.

```bash
docker compose up --build
```

Pronto: abra **<http://localhost:8080>**.

| Serviço | Endereço | O que é |
| --- | --- | --- |
| `web` | <http://localhost:8080> | Front-end Vue servido pelo nginx, que encaminha `/api` para a API |
| `api` | <http://localhost:8081/api/projetos> | API Spring Boot (só em `127.0.0.1`) |
| `db` | interno | PostgreSQL 17 com volume persistente; o Flyway cria o esquema e os dados na primeira subida |

<details>
<summary><strong>Sem Docker (modo de desenvolvimento)</strong></summary>

<br>

Precisa de Java 17 e Node 22 ou mais recente. A API usa H2 em modo PostgreSQL, com as mesmas migrações Flyway.

```bash
# terminal 1: API em http://localhost:8081
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# terminal 2: front-end em http://localhost:5173 (encaminha /api para a 8081)
cd frontend && npm install && npm run dev
```

Para apontar o Vite para outra porta da API: `TERRITORIO_API_URL=http://localhost:9090 npm run dev`.

</details>

---

## Tutorial: da obra no mapa à vistoria salva

O percurso abaixo funciona igual no computador e no celular. Leva cerca de um minuto.

### 1. Abra o mapa

O site abre no **Ceará**, com o mapa ocupando a maior parte da tela e a lista de projetos ao lado. O selo vermelho mostra quantas pendências da simulação cada projeto tem. Em **Ver todos no Brasil**, o mapa voa até a visão dos cinco projetos.

<p align="center">
  <img src="docs/imagens/01-mapa-ceara.png" alt="Mapa do Ceará com Fortaleza e Limoeiro do Norte marcados e a lista de projetos à direita" width="49%">
  <img src="docs/imagens/02-mapa-brasil.png" alt="Mapa do Brasil com os cinco projetos: Manaus, Fortaleza, Limoeiro do Norte, João Pessoa e Petrolina" width="49%">
</p>

### 2. Escolha a obra e o local

Toque em **Linha Leste do Metrô**. Como o projeto tem três estações documentadas, o mapa enquadra todas e a lista mostra cada uma para você escolher. Toque em **Estação Colégio Militar**, na lista ou no próprio mapa: os dois fazem a mesma seleção.

O mapa aproxima, destaca o ponto com o nome ao lado e abre a **ficha compacta**. No celular, a lista vira uma folha recolhível e dá lugar à ficha, e o ponto para sempre acima dela.

<table>
  <tr>
    <td align="center" width="50%"><img src="docs/imagens/05-celular-lista.png" alt="Celular: lista aberta com as três estações da Linha Leste e os pontos no mapa" width="300"></td>
    <td align="center" width="50%"><img src="docs/imagens/06-celular-ficha.png" alt="Celular: satélite aproximado na Estação Colégio Militar com a ficha compacta embaixo" width="300"></td>
  </tr>
  <tr>
    <td align="center"><sub>A lista mostra os locais do projeto escolhido</sub></td>
    <td align="center"><sub>Ficha compacta: projeto, local e as duas ações</sub></td>
  </tr>
</table>

**Detalhes do local** (imagem do topo) abre, sem sair do mapa:

- descrição do local;
- **latitude e longitude** com botão **Copiar** (`-3.73008, -38.51771`);
- **precisão**: *Local identificado*, *Localização aproximada* ou *Referência municipal*;
- **fonte da localização**, com link para o elemento do OpenStreetMap;
- **data da imagem de satélite** naquele ponto (ex.: *Capturada em 19/09/2025*);
- **Abrir no Google Maps** exatamente nas mesmas coordenadas, **Inclinar (3D)** e **Ver projeto**.

Os botões **Mapa / Satélite** trocam o fundo a qualquer momento.

### 3. Registre a vistoria

Toque em **Simular vistoria**. O formulário abre com o projeto e a estação já definidos, em **uma coluna só**, também no computador.

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/imagens/07a-celular-formulario.png" alt="Formulário Nova vistoria vazio, com data, etapa, avanço, Pendências (1) e Observação e fotos" width="250"></td>
    <td align="center" width="33%"><img src="docs/imagens/07b-celular-preenchido.png" alt="Formulário preenchido: avanço 50%, Anterior 42% · Previsto 60%, Avanço de 8 pontos percentuais, pendência marcada como resolvida" width="250"></td>
    <td align="center" width="33%"><img src="docs/imagens/07c-celular-confirmacao.png" alt="Confirmação Vistoria salva com a frase do local e do avanço e os botões Ver histórico e Voltar ao mapa" width="250"></td>
  </tr>
  <tr>
    <td align="center"><sub>Contexto já preenchido</sub></td>
    <td align="center"><sub>Medição e pendência</sub></td>
    <td align="center"><sub>Confirmação</sub></td>
  </tr>
</table>

Para refazer o exemplo das imagens:

1. **Etapa ou trecho:** escolha *Trecho A · Revestimento e acabamentos do túnel*. Aparece **Anterior 42% · Previsto 60%**.
2. **Avanço acumulado:** digite `50`. Ao lado do campo aparece **Avanço de 8 pontos percentuais**. Valores fora de 0 a 100, ou abaixo da medição anterior, são apontados na hora.
3. **Pendências (1):** abra a seção e marque *Trecho A · Sinalização provisória* como **resolvida**. Se você não tocar nela, ela **continua aberta** para a próxima visita. Também dá para **adicionar pendência**.
4. **Observação e fotos:** escreva o relato e anexe até 6 fotos, com prévia, ampliação e remoção antes de salvar. As fotos são reduzidas no próprio celular antes do envio.
5. **Salvar vistoria:** o botão fica sempre à vista no celular.

A data vem preenchida com o dia de hoje no formato `dd/mm/aaaa` e não aceita datas futuras. Para trocar de estação, toque em **Alterar**: as pendências e as etapas sugeridas acompanham a nova estação.

### 4. Confira o histórico

Depois de salvar, uma frase confirma o local e o avanço gravado. Você tem dois caminhos:

- **Voltar ao mapa** reabre o mapa com a estação ainda selecionada.
- **Ver histórico** leva à ficha do projeto, com o resumo **O que mudou nesta vistoria?** e a linha nova destacada no histórico.

<p align="center">
  <img src="docs/imagens/09-o-que-mudou.png" alt="Resumo O que mudou nesta vistoria, última vistoria, pendências abertas zeradas e barras de avanço físico das etapas" width="49%">
  <img src="docs/imagens/08-historico.png" alt="Tabela Histórico de vistorias com a vistoria nova destacada: 42% para 50%, pendência resolvida e observação" width="49%">
</p>

As barras de **avanço físico** mostram o executado (laranja forte) contra o previsto (laranja claro). Recarregue a página: tudo continua lá, porque está no PostgreSQL. O selo do projeto no mapa passa de 1 pendência para nenhuma.

### 5. Leia sobre a obra

Na mesma ficha, **Sobre a obra** separa o que é público do que é simulado: atuação da Quanta, marco documentado com a data da fonte, fotografia (exibida só quando a reutilização está confirmada; senão, *Ver fotografia na fonte*) e os locais documentados com coordenadas e fonte.

<p align="center">
  <img src="docs/imagens/10-sobre-a-obra.png" alt="Seção Sobre a obra com Atuação da Quanta, Marco documentado de 12/05/2025 e Locais documentados" width="900">
</p>

### Para explorar mais

- **Cada projeto tem a sua simulação.** Abra o PROSAMIM em Manaus: a vistoria de Fortaleza não aparece lá.
- **Restaurar demonstração**, na ficha, volta só aquele projeto ao cenário inicial, depois de uma confirmação.
- **Simular vistoria** no cabeçalho, sem nada escolhido no mapa, pede projeto **e** local antes de abrir o formulário.
- **Link direto:** `/projetos/linha-leste-metro/vistoria?local=<id>` abre a vistoria no mesmo contexto, inclusive depois de recarregar.

---

## Idiomas e modo escuro

<p align="center">
  <img src="docs/imagens/12-menu-idiomas.png" alt="Menu de idiomas aberto no cabeçalho, com as bandeiras do Brasil, do Reino Unido e da Espanha" width="540">
</p>

No cabeçalho, a **bandeira** abre o menu de idiomas: **Português**, **English** e **Español**. Ao lado, o botão de **lua/sol** alterna entre o modo claro e o escuro. No celular, para o cabeçalho caber em telas de 360 px, o modo escuro fica dentro do mesmo menu da bandeira.

<p align="center">
  <img src="docs/imagens/11-escuro-espanhol.png" alt="Mapa em espanhol e no modo escuro, com a ficha da Estação Colégio Militar aberta" width="68%">
  <img src="docs/imagens/13-celular-escuro-ingles.png" alt="Formulário de vistoria no celular, em inglês e no modo escuro" width="24%">
</p>

- **Primeira visita:** o idioma segue o navegador (espanhol ou inglês; qualquer outro abre em português) e o tema segue a preferência do sistema operacional. A escolha do visitante fica salva no navegador.
- **Tudo traduzido:** telas, mensagens de validação, textos para leitores de tela, títulos das páginas e até os controles do mapa (*Zoom in*, *Acercar*). O atributo `lang` da página acompanha o idioma.
- **Datas sempre em dia/mês/ano:** por isso o inglês usa a variante britânica (`dd/mm/yyyy`), com a bandeira do Reino Unido.
- **Conteúdo das fontes continua em português:** nomes de projetos e estações, descrições, marcos e os dados da simulação vêm do banco como foram publicados. Fora do português, a ficha avisa isso uma vez. As bandeiras são desenhadas em SVG, porque o Windows não mostra emojis de bandeira.
- **Sem dependência nova:** um módulo próprio (`frontend/src/i18n`) com um dicionário por idioma. O português é a referência, e o TypeScript recusa a compilação se faltar ou sobrar uma chave em inglês ou espanhol.
- **Modo escuro por variáveis CSS:** as mesmas variáveis ganham outros valores em `:root[data-tema='escuro']`. O laranja das ações se mantém, e o laranja usado como texto clareia para manter o contraste. O tema é aplicado antes de o app montar, sem piscar.

---

## Como foi pensado

O fluxo segue o artigo *Bentham Obras: Um Sistema de Gestão Inteligente para a Construção Civil* (WebMedia 2019), que descreve o sistema real da Quanta:

| No artigo | No Território |
| --- | --- |
| **Iniciar Jornada** (Fig. 4a): o contexto da visita é escolhido uma vez | Escolher a estação no mapa define o contexto. A vistoria já abre com projeto e local, e o link preserva os dois. |
| **Diário de Obra** (Fig. 4b): categorias abertas sob demanda | O formulário tem só o essencial à vista. **Pendências** e **Observação e fotos** abrem quando a pessoa precisa. |
| **Não conformidade** (Fig. 5) persiste entre visitas | Pendência não avaliada continua aberta. Cada vistoria registra se abriu, manteve ou resolveu cada item (`vistoria_pendencia`). |
| **Gráfico S** (Fig. 3): financeiro separado do físico | O Território mede só o **avanço físico** da etapa e diz isso na tela, para não misturar com o avanço financeiro. |

**Princípios de interface**

- Rótulos curtos, sem instruções óbvias, datas duplicadas, painéis vazios ou avisos repetidos. O aviso de simulação aparece **uma vez por tela**.
- Alvos de toque de pelo menos 44 px, foco de teclado visível e campos de 16 px (o iOS não dá zoom ao focar).
- O mapa nunca esconde o ponto escolhido: a câmera desloca o alvo para a área livre, acima da ficha no celular ou ao lado dela no computador.

**Regras sobre os dados**

- **Fato público** só com fonte e data da fonte. Fotografia só quando a licença permite reutilização; caso contrário, um link para a fonte. Nunca imagens genéricas ou geradas.
- **Dado simulado** sempre identificado como *Vistoria simulada · Dados de demonstração*. As etapas, medições e pendências do cenário inicial são fictícias.
- **Posição** sempre com a fonte geográfica e o nível de precisão. Uma referência municipal não serve como local de vistoria.

---

## Arquitetura

```mermaid
flowchart LR
    U["Navegador<br>(celular ou computador)"] -->|":8080"| W["nginx<br>Vue 3 + TypeScript + MapLibre"]
    W -->|"/api"| A["API Spring Boot 4<br>Java 17"]
    A -->|"JPA / Flyway"| D[("PostgreSQL 17")]
    U -.->|"mapas e satélite"| T["Esri · OpenFreeMap · AWS Terrain"]
    U -.->|"data da imagem"| I["Esri World Imagery<br>(metadados)"]
```

- **Backend:** Spring Boot 4 com Spring Data JPA (`ddl-auto=validate`: quem cria o esquema é o Flyway), Bean Validation e erros em [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) (`ProblemDetail`) com mensagens em português prontas para exibir. A vistoria, as decisões sobre pendências e as fotos são gravadas **numa única transação**. Um `Clock` no fuso `America/Fortaleza` decide o que é "hoje".
- **Frontend:** Vue 3 com `<script setup>`, TypeScript em modo estrito, Vue Router, tradução e tema próprios e um store reativo do mapa salvo em `sessionStorage`, para que voltar de outra tela reabra o mapa exatamente como estava. MapLibre GL 6 com marcadores em DOM, que são botões acessíveis por teclado.
- **Infra:** Docker Compose com três serviços. O nginx serve o build estático com cache longo para arquivos com hash e aceita uploads de até 20 MB.

### Modelo de dados

```mermaid
erDiagram
    PROJETO ||--o{ PROJETO_LOCAL : "tem"
    PROJETO ||--o{ FOTO_DOCUMENTAL : "ilustra"
    PROJETO ||--o{ ETAPA : "acompanha"
    PROJETO_LOCAL ||--o{ ETAPA : "localiza"
    ETAPA ||--o{ VISTORIA : "medida em"
    PROJETO_LOCAL ||--o{ VISTORIA : "visitado em"
    PROJETO_LOCAL ||--o{ PENDENCIA : "fica em"
    VISTORIA ||--o{ VISTORIA_PENDENCIA : "decide"
    PENDENCIA ||--o{ VISTORIA_PENDENCIA : "abriu, manteve ou resolveu"
    VISTORIA ||--o{ FOTO_VISTORIA : "registra"
```

| Migração | O que faz |
| --- | --- |
| `V1`, `V2` | Esquema e os projetos documentados |
| `V3` | Obra fictícia da primeira versão (removida na V6) |
| `V4`, `V5` | Projetos de gerenciamento de programas (PISF e Polos Regionais), locais e câmera |
| `V6` | Locais com fonte e precisão; simulação por projeto (etapas, vistorias, pendências) |
| `V7` | Fotos da vistoria (`foto_vistoria`) |

> Migrações já aplicadas nunca são editadas: correções entram como migração nova.

---

## API

Tudo da simulação fica sob o identificador do projeto, então não há como uma vistoria de Fortaleza tocar em dados de Manaus. A API recusa etapa, local ou pendência de outro projeto.

| Método | Rota | Descrição |
| --- | --- | --- |
| `GET` | `/api/projetos` | Projetos com locais e indicadores da simulação |
| `GET` | `/api/projetos/{id}` | Ficha completa: marco, fontes, fotos, locais |
| `GET` | `/api/projetos/{id}/acompanhamento` | Etapas com a última medição, pendências abertas e histórico |
| `GET` | `/api/projetos/{id}/vistorias/{vistoriaId}` | Uma vistoria e tudo o que ela mudou |
| `POST` | `/api/projetos/{id}/vistorias` | Registra a vistoria em JSON, ou em `multipart/form-data` com a parte `vistoria` (JSON) e até 6 partes `fotos` (JPEG, PNG ou WebP, até 3 MB cada) |
| `GET` | `/api/projetos/{id}/vistorias/{vistoriaId}/fotos/{fotoId}` | Conteúdo de uma foto |
| `DELETE` | `/api/projetos/{id}/simulacao` | Restaura a simulação **só deste projeto** |

<details>
<summary><strong>Exemplo: registrar a vistoria do tutorial</strong></summary>

<br>

Os IDs de local e pendência dependem do banco: consulte `GET /api/projetos/linha-leste-metro` e `/acompanhamento` antes.

```bash
curl -X POST http://localhost:8081/api/projetos/linha-leste-metro/vistorias \
  -H "Content-Type: application/json" \
  -d '{
    "dataVistoria": "2026-12-02",
    "etapaId": "ll-trecho-a-revestimento",
    "localId": 1,
    "avancoMedido": 50,
    "observacao": "Juntas das aduelas do trecho A seladas.",
    "pendencias": [{ "pendenciaId": 1, "decisao": "RESOLVER", "nota": "Placa de acesso reposta e fixada." }],
    "novasPendencias": []
  }'
```

A resposta (`201 Created`) traz a evolução calculada pelo servidor:

```json
{ "avancoAnterior": 42, "avancoMedido": 50, "evolucaoPontos": 8, "diferencaPrevisto": -10,
  "local": { "nome": "Estação Colégio Militar" },
  "pendencias": [{ "titulo": "Trecho A · Sinalização provisória", "acao": "RESOLVIDA" }] }
```

Erros chegam em português (`422`):

```json
{ "title": "Regra de negócio não atendida",
  "detail": "O avanço acumulado (49%) não pode ser menor que a medição anterior desta etapa (50%)." }
```

</details>

---

## Testes

```bash
cd backend && ./mvnw test   # 26 testes, em PostgreSQL real embutido (não precisa de Docker)
cd frontend && npm test     # 14 testes de regras da interface e dos idiomas
```

| Camada | O que é verificado |
| --- | --- |
| **API** (`ProjetoApiTest`, `SimulacaoApiTest`) | O percurso de 1 minuto (42% → 50%, pendência resolvida, recarga); pendência mantida ou nova; recusa de etapa, local ou pendência de outro projeto; referência municipal recusada como local; faixa de 0 a 100 e data futura; restauração por projeto; fotos gravadas, servidas só pelo projeto certo e apagadas na restauração; arquivo que não é imagem desfaz a transação inteira; **visita que não mexe na pendência a mantém aberta e grava etapa e local corretos** |
| **Cálculo** (`AvancoCalculoTest`) | Evolução em pontos, diferença para o previsto, medição abaixo da anterior |
| **Interface** (`vistoria.test.ts`) | Máscara e leitura de `dd/mm/aaaa` (inclusive 31/02), validação campo a campo, "Avanço de N pontos percentuais", "O que mudou" e o link do Google Maps; os mesmos textos em inglês e espanhol; dicionários com as mesmas chaves e nenhum texto vazio |

---

## Mapa e dados geográficos

Nenhuma chave de API é necessária. A visão geral usa um mapa físico suave; ao se aproximar, a imagem de satélite entra sobre relevo 3D, e o MapLibre faz o voo entre os projetos.

| Camada | Fonte |
| --- | --- |
| Mapa físico e imagem de satélite | Esri World Physical Map e World Imagery (atribuição exibida no mapa) |
| Data da imagem de satélite | Metadados públicos do Esri World Imagery, consultados para o ponto exato |
| Rótulos e divisas | OpenFreeMap / OpenMapTiles, dados © OpenStreetMap |
| Relevo | AWS Terrain Tiles (Mapzen, SRTM) |
| Limites do Ceará, Paraíba, Pernambuco e Amazonas | IBGE (malhas estaduais) |

**Locais documentados.** Município, projeto e local são informações distintas. Cada local tem a fonte geográfica da posição e um nível de precisão:

- **Local identificado:** o elemento mapeado é o próprio local. Ex.: Estação Colégio Militar, nó OSM [6943941989](https://www.openstreetmap.org/node/6943941989), Wikidata Q17854328.
- **Localização aproximada:** ponto representativo de algo extenso ou sem endereço exato. Ex.: trecho da Avenida Beira Rio, Reservatório Jati.
- **Referência municipal:** só o município está confirmado. Ex.: Petrolina, informada pelo portfólio da Quanta.

> As bases da Esri são usadas aqui por serem abertas a consulta com atribuição, adequadas a um projeto de portfólio sem fins comerciais. Para uso comercial, troque por uma base com contrato próprio em `frontend/src/map/estilo.ts`. As capturas de tela deste README mostram imagens do Esri World Imagery.

---

## Fontes documentais

Os marcos refletem **a data da fonte** e não afirmam nada sobre o andamento atual das obras. Os cinco projetos são todos os listados na seção [Bentham Obras do portfólio da Quanta](https://quantaconsultoria.com/servicos/bentham-obras/). O portfólio informa apenas título e local; marcos e fotos vêm das fontes públicas abaixo.

| Projeto | Fonte do marco | Fotografia |
| --- | --- | --- |
| **Linha Leste do Metrô** · Fortaleza/CE | [Governo do Ceará, 12/05/2025](https://www.ce.gov.br/2025/05/12/linha-leste-do-metro-de-fortaleza-tem-primeiro-tunel-concluido-apos-escavacao-de-1-734-metros/): tuneladora conclui 1.734 m do primeiro túnel, entre as estações Chico da Silva e Colégio Militar | Cobertura fotográfica do Governo do Ceará. O site informa "todos os direitos reservados", sem licença: **reutilização não confirmada**, então a ficha leva à fonte. |
| **Programa João Pessoa Sustentável** · João Pessoa/PB | [Prefeitura de João Pessoa (UEP), 22/07/2026](https://sites.joaopessoa.pb.gov.br/uep/2026/07/22/vistorias-dos-moradores-marcam-nova-etapa-da-entrega-dos-habitacionais-do-complexo-beira-rio/): visita de futuros moradores aos apartamentos do Complexo Beira Rio | Fotos de Rejane Negreiros e Geisyellen Tháffyne. Também "todos os direitos reservados": **reutilização não confirmada**, com link para a fonte. |
| **PROSAMIM** · Manaus/AM | [*Caminhos para planejar cidades integradas*](https://www.gov.br/cidades/pt-br/acesso-a-informacao/acoes-e-programas/desenvolvimento-urbano-e-metropolitano/projeto-cidade-presente/CaminhosParaPlanejarCidadesIntegradas.pdf#page=82) (Ministério das Cidades / GIZ, jul. 2025), p. 82: Parque Largo Mestre Chico | Fotografias aéreas "antes" e "depois", crédito original **© UGPE.AM.GOV.BR**. A p. 3 do livro permite reprodução para fins não comerciais, citando a GIZ. Enquadramento original preservado. |
| **Programa de Desenvolvimento Urbano de Polos Regionais** · Vale do Jaguaribe e Vale do Acaraú/CE | [Governo do Ceará, 17/07/2016](https://www.ceara.gov.br/2016/07/17/passeio-ciclistico-marca-inauguracao-da-avenida-do-contorno-em-limoeiro-do-norte/): inauguração da Avenida do Contorno de Limoeiro do Norte (8,7 km, BID). Cidades-polo conforme a [Secretaria das Cidades](https://www.cidades.ce.gov.br/programa-de-desenvolvimento-urbano-de-polos-regionais-do-ceara/) | Fotos de Marcos Studart / Governo do Ceará, "todos os direitos reservados": **reutilização não confirmada**, com link para a fonte. |
| **Programa de Integração do Rio São Francisco (PISF)** · Petrolina/PE | [Ministério da Integração e do Desenvolvimento Regional, 26/06/2020](https://www.gov.br/mdr/pt-br/noticias/presidente-jair-bolsonaro-aciona-comporta-e-aguas-do-projeto-sao-francisco-chegam-ao-ceara): águas do Eixo Norte chegam ao Ceará pelo Reservatório Jati | Vista aérea do canal, de Alan Santos/PR, **CC BY 2.0**, via [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:2020-06-25_Chegada_das_%C3%A1guas_do_Rio_S%C3%A3o_Francisco_ao_Cear%C3%A1_-_05.jpg). Exibida com recorte, que a licença permite, e com crédito. |

Para exibir uma fotografia que hoje aponta para a fonte: obtenha a autorização do titular, coloque o arquivo em `frontend/public/media/` e crie uma migração Flyway que preencha `arquivo`, `largura`, `altura` e `reutilizacao_confirmada = true` em `foto_documental`.

---

## Estrutura do repositório

```
.
├── backend/                      API Spring Boot (Java 17)
│   └── src/main/
│       ├── java/dev/kaike/territorio/
│       │   ├── projeto/          projetos, locais, fotos documentais
│       │   ├── simulacao/        etapas, vistorias, pendências, fotos da vistoria
│       │   └── web/              erros da API em RFC 9457
│       └── resources/db/migration/   V1 … V7 (Flyway)
├── frontend/                     Vue 3 + TypeScript + Vite
│   ├── src/
│   │   ├── views/                mapa, ficha do projeto, nova vistoria, escolha de projeto e local
│   │   ├── components/           mapa (MapLibre), ficha do local, acompanhamento, fotos
│   │   ├── map/                  estilo, câmera, data da imagem, worker
│   │   ├── lib/                  regras da vistoria, datas, coordenadas, redução de fotos
│   │   ├── stores/               estado do mapa (sobrevive à navegação)
│   │   ├── i18n/                 dicionários pt, en e es
│   │   ├── tema.ts               modo claro e escuro
│   │   └── api/                  cliente e tipos da API
│   └── nginx.conf
├── docs/imagens/                 capturas de tela deste README
└── docker-compose.yml
```

---

<p align="center"><sub>Estudo independente de portfólio · Kaike Ferreira Alves</sub></p>
