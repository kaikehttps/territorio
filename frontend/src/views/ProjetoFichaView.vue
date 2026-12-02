<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api, ErroDeApi } from '../api/cliente'
import type { Foto, ProjetoDetalhe } from '../api/tipos'
import AcompanhamentoDoProjeto from '../components/AcompanhamentoDoProjeto.vue'
import ComparadorAntesDepois from '../components/ComparadorAntesDepois.vue'
import FotoDocumental from '../components/FotoDocumental.vue'
import { idioma, t } from '../i18n'
import { formatarCoordenada, rotuloPrecisao, urlGoogleMaps } from '../lib/coordenadas'
import { formatarData } from '../lib/formato'
import { escolherProjeto, mapaStore } from '../stores/mapaStore'

const props = defineProps<{ id: string }>()
const rota = useRoute()

const projeto = ref<ProjetoDetalhe | null>(null)
const carregando = ref(true)
const erro = ref<string | null>(null)

const antes = computed<Foto | undefined>(() => projeto.value?.fotos.find((f) => f.papel === 'ANTES'))
const depois = computed<Foto | undefined>(() => projeto.value?.fotos.find((f) => f.papel === 'DEPOIS'))
const comparacao = computed(() => !!antes.value?.arquivo && !!depois.value?.arquivo)
const principal = computed<Foto | undefined>(() => projeto.value?.fotos.find((f) => f.papel === 'PRINCIPAL') ?? projeto.value?.fotos[0])
/** Foto exibida na ficha: só quando a reutilização está confirmada. */
const fotoExibida = computed(() => !comparacao.value && principal.value?.arquivo ? principal.value : undefined)
/** Quando a fotografia só está disponível na fonte, ela vira um link discreto junto ao marco. */
const fotoSoNaFonte = computed(() => (!comparacao.value && principal.value && !principal.value.arquivo ? principal.value : undefined))
const referencia = computed<Foto | undefined>(() => (comparacao.value ? depois.value : fotoExibida.value))

const vistoriaDestacada = computed(() => (rota.query.vistoria ? Number(rota.query.vistoria) : null))
const pendenciaDestacada = computed(() => (rota.query.pendencia ? Number(rota.query.pendencia) : null))

const caminhoDoMapa = computed(() =>
  mapaStore.escopo === 'br' || (projeto.value && projeto.value.uf !== 'CE') ? t().mapa.tituloBrasil : t().mapa.tituloCeara,
)
const comTituloLongo = computed(() => (projeto.value?.nome.length ?? 0) > 42)

/** A vistoria abre com o local em exploração no mapa, se for um ponto documentado deste projeto. */
const rotaDaVistoria = computed(() => {
  const local = projeto.value?.locais.find((l) => l.id === mapaStore.localAtivoId && mapaStore.selecionadoId === props.id)
  return { name: 'vistoria', params: { id: props.id }, query: local && local.precisao !== 'MUNICIPAL' ? { local: String(local.id) } : {} }
})

/** Ao abrir a ficha por link direto, o mapa passa a apontar para este projeto na volta. */
function sincronizarMapa(aberto: ProjetoDetalhe): void {
  if (mapaStore.selecionadoId !== aberto.id) {
    if (aberto.uf !== 'CE') mapaStore.escopo = 'br'
    mapaStore.camera = null
  }
  escolherProjeto(aberto.id)
}

async function carregar(id: string): Promise<void> {
  carregando.value = true
  erro.value = null
  projeto.value = null
  try {
    projeto.value = await api.obterProjeto(id)
    sincronizarMapa(projeto.value)
    document.title = `${projeto.value.nome} · Território · Quanta`
  } catch (e) {
    erro.value = e instanceof ErroDeApi && e.status === 404 ? t().projeto.naoEncontrado : e instanceof ErroDeApi ? e.message : t().projeto.erro
  } finally {
    carregando.value = false
  }
}

watch(() => props.id, carregar, { immediate: true })
</script>

<template>
  <div class="ficha">
    <nav class="ficha__caminho" :aria-label="t().projeto.voceEstaEm">
      <RouterLink to="/">{{ caminhoDoMapa }}</RouterLink>
      <span aria-hidden="true">/</span>
      <span aria-current="page" class="ficha__caminho-atual">{{ projeto?.nome ?? '…' }}</span>
    </nav>

    <p v-if="carregando" class="ficha__estado" role="status">{{ t().projeto.carregando }}</p>

    <div v-else-if="erro" class="ficha__estado ficha__estado--erro" role="alert">
      <p>{{ erro }}</p>
      <RouterLink to="/" class="botao botao--primario">{{ t().projeto.voltarAoMapa }}</RouterLink>
    </div>

    <template v-else-if="projeto">
      <header class="ficha__cabecalho">
        <div>
          <h1 :class="{ 'ficha__titulo--longo': comTituloLongo }">{{ projeto.nome }}</h1>
          <p class="ficha__local">{{ projeto.municipio }} · {{ projeto.uf }} · {{ projeto.areaAtuacao }}</p>
          <RouterLink to="/" class="ficha__voltar">← {{ t().projeto.voltarAoMapa }}</RouterLink>
        </div>
        <RouterLink :to="rotaDaVistoria" class="botao botao--primario ficha__iniciar">{{ t().ficha.simularVistoria }}</RouterLink>
      </header>

      <nav class="ficha__secoes" :aria-label="t().projeto.secoes">
        <a href="#acompanhamento">{{ t().projeto.acompanhamento }}</a>
        <a href="#sobre-a-obra">{{ t().projeto.sobreAObra }}</a>
      </nav>

      <AcompanhamentoDoProjeto
        :projeto-id="projeto.id"
        :projeto-nome="projeto.nome"
        :vistoria-destacada="vistoriaDestacada"
        :pendencia-destacada="pendenciaDestacada"
      />

      <section id="sobre-a-obra" class="sobre" aria-labelledby="titulo-sobre">
        <header class="sobre__cabecalho">
          <h2 id="titulo-sobre">{{ t().projeto.sobreAObra }}</h2>
          <p class="selo-fontes">{{ t().projeto.fontesPublicas }}</p>
          <p v-if="idioma !== 'pt'" class="aviso-idioma">{{ t().comum.conteudoEmPortugues }}</p>
        </header>

        <div v-if="comparacao || fotoExibida" class="ficha__imagem">
          <ComparadorAntesDepois v-if="comparacao && antes && depois" :antes="antes" :depois="depois" :rotulo="projeto.destaque?.titulo ?? projeto.nome" />
          <div v-else-if="fotoExibida" class="ficha__foto">
            <FotoDocumental :foto="fotoExibida" variante="panoramica" />
          </div>

          <dl v-if="referencia" class="ficha__creditos">
            <div v-if="comparacao && antes && depois" class="ficha__credito-legenda">
              <dt class="visualmente-oculto">{{ t().projeto.legenda }}</dt>
              <dd><strong>{{ t().projeto.antes }}</strong> {{ antes.legenda }} <strong>{{ t().projeto.depois }}</strong> {{ depois.legenda }}</dd>
            </div>
            <div v-else class="ficha__credito-legenda">
              <dt class="visualmente-oculto">{{ t().projeto.legenda }}</dt>
              <dd>{{ referencia.legenda }}</dd>
            </div>
            <div><dt>{{ t().projeto.credito }}</dt><dd>{{ referencia.credito }}</dd></div>
            <div v-if="referencia.dataRegistro"><dt>{{ t().projeto.dataRegistro }}</dt><dd>{{ formatarData(referencia.dataRegistro) }}</dd></div>
            <div v-if="referencia.baseReutilizacao"><dt>{{ t().projeto.reutilizacao }}</dt><dd>{{ referencia.baseReutilizacao }}</dd></div>
            <div>
              <dt>{{ t().projeto.fonte }}</dt>
              <dd>
                {{ referencia.fonte.nome }} ·
                <a :href="referencia.fonte.url" target="_blank" rel="noopener noreferrer">{{ t().projeto.consultarFonte }}<span class="visualmente-oculto"> {{ t().comum.novaAba }}</span></a>
              </dd>
            </div>
          </dl>
        </div>

        <div class="ficha__blocos">
          <section class="bloco" aria-labelledby="titulo-atuacao">
            <h3 id="titulo-atuacao">{{ t().projeto.atuacao }}</h3>
            <p class="bloco__texto">{{ projeto.atuacaoQuanta }}</p>
            <div v-if="projeto.destaque" class="bloco__destaque">
              <h4>{{ projeto.destaque.titulo }}</h4>
              <p>{{ projeto.destaque.texto }}</p>
            </div>
            <p class="bloco__rodape">
              <a :href="projeto.portfolioUrl" target="_blank" rel="noopener noreferrer">{{ t().projeto.verPortfolio }}<span class="visualmente-oculto"> {{ t().comum.novaAba }}</span></a>
            </p>
          </section>

          <section class="bloco" aria-labelledby="titulo-marco">
            <h3 id="titulo-marco">{{ t().projeto.marco }}</h3>
            <p class="bloco__data">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <rect x="3.5" y="5" width="17" height="15.5" rx="2.5" />
                <path d="M3.5 10h17M8 3v4M16 3v4" />
              </svg>
              <span><span class="visualmente-oculto">{{ t().projeto.dataDaFonte }} </span>{{ projeto.marco.dataRotulo }}</span>
            </p>
            <p class="bloco__texto bloco__texto--forte">{{ projeto.marco.titulo }}</p>
            <p class="bloco__texto">{{ projeto.marco.texto }}</p>
            <p v-if="fotoSoNaFonte" class="bloco__foto-fonte">
              {{ fotoSoNaFonte.legenda }}
              <a :href="fotoSoNaFonte.fonte.url" target="_blank" rel="noopener noreferrer">{{ t().projeto.verFotoNaFonte }}<span class="visualmente-oculto"> {{ t().comum.novaAba }}</span></a>
              <span class="bloco__credito">{{ fotoSoNaFonte.credito }}</span>
            </p>
            <p class="bloco__aviso">{{ t().projeto.avisoMarco }}</p>
            <p class="bloco__rodape">
              {{ projeto.fonte.nome }} ·
              <a :href="projeto.fonte.url" target="_blank" rel="noopener noreferrer">{{ t().projeto.consultarFonte }}<span class="visualmente-oculto"> {{ t().comum.novaAba }}</span></a>
            </p>
          </section>
        </div>

        <section class="bloco locais" aria-labelledby="titulo-locais">
          <h3 id="titulo-locais">{{ t().projeto.locais }}</h3>
          <ul>
            <li v-for="l in projeto.locais" :key="l.id">
              <span class="locais__nome">{{ l.nome }}</span>
              <span class="locais__precisao">{{ rotuloPrecisao(l.precisao) }}</span>
              <span class="locais__coord">{{ formatarCoordenada(l.latitude) }}, {{ formatarCoordenada(l.longitude) }} · {{ l.municipio }}/{{ l.uf }}</span>
              <span class="locais__fonte">
                <a :href="l.fonte.url" target="_blank" rel="noopener noreferrer">{{ l.fonte.nome }}</a> ·
                <a :href="urlGoogleMaps(l.latitude, l.longitude)" target="_blank" rel="noopener noreferrer">{{ t().projeto.googleMaps }}</a>
              </span>
            </li>
          </ul>
        </section>
      </section>
    </template>
  </div>
</template>

<style scoped>
.ficha {
  max-width: var(--largura-max);
  margin: 0 auto;
  padding: 34px var(--margem) 24px;
}

.ficha__caminho {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 15px;
  font-weight: 500;
}

.ficha__caminho a {
  color: var(--tinta);
  text-decoration: none;
}

.ficha__caminho a:hover {
  text-decoration: underline;
  text-underline-offset: 3px;
}

.ficha__caminho-atual {
  color: var(--laranja-tinta);
  font-weight: 700;
}

.ficha__cabecalho {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 32px;
  margin: 18px 0 18px;
}

.ficha__cabecalho h1 {
  font-size: clamp(40px, 4.2vw, 60px);
  line-height: 1.04;
}

.ficha__titulo--longo {
  max-width: 1000px;
  font-size: clamp(30px, 3vw, 44px) !important;
}

.ficha__local {
  margin-top: 10px;
  color: var(--tinta-suave);
  font-size: 19px;
  font-weight: 500;
}

.ficha__voltar {
  display: inline-block;
  margin-top: 10px;
  color: var(--tinta);
  font-size: 15px;
  font-weight: 600;
  text-underline-offset: 3px;
}

.ficha__iniciar {
  flex: none;
  min-height: 52px;
  margin-top: 8px;
  padding: 0 26px;
  font-size: 17px;
}

.ficha__secoes {
  display: flex;
  gap: 8px;
  margin-bottom: 22px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--linha-forte);
}

.ficha__secoes a {
  padding: 6px 14px;
  border-radius: 999px;
  background: var(--papel-2);
  color: var(--tinta);
  font-size: 14px;
  font-weight: 700;
  text-decoration: none;
}

.ficha__secoes a:hover {
  background: var(--laranja-fundo);
  color: var(--laranja-tinta);
}

.sobre {
  display: grid;
  gap: 18px;
  margin-top: 40px;
  scroll-margin-top: calc(var(--altura-cabecalho) + 16px);
}

.sobre__cabecalho h2 {
  font-size: 30px;
}

.aviso-idioma {
  max-width: 70ch;
  margin-top: 10px;
  color: var(--tinta-suave);
  font-size: 14px;
  font-style: italic;
}

.selo-fontes {
  display: inline-block;
  margin-top: 8px;
  padding: 3px 12px;
  border-radius: 999px;
  background: var(--sucesso-fundo);
  color: var(--sucesso);
  font-size: 12.5px;
  font-weight: 700;
}

.ficha__foto {
  height: 320px;
}

.ficha__creditos {
  display: grid;
  gap: 6px;
  margin: 14px 0 0;
  padding: 0 4px;
  color: var(--tinta-suave);
  font-size: 14px;
}

.ficha__creditos div {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 8px;
}

.ficha__creditos dt {
  font-weight: 700;
  color: var(--tinta);
}

.ficha__creditos dt::after {
  content: ':';
}

.ficha__creditos dd {
  margin: 0;
}

.ficha__credito-legenda dd {
  color: var(--tinta);
  font-size: 15px;
  font-weight: 500;
}

.ficha__blocos {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.bloco {
  display: grid;
  align-content: start;
  gap: 12px;
  padding: 22px 26px;
  background: var(--superficie);
  border: 1px solid var(--linha);
  border-radius: var(--raio);
}

.bloco h3 {
  font-size: 22px;
}

.bloco h4 {
  font-size: 16px;
  letter-spacing: -0.01em;
}

.bloco__texto {
  font-size: 16.5px;
  line-height: 1.55;
}

.bloco__texto--forte {
  font-weight: 700;
}

.bloco__data {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--laranja-tinta);
  font-size: 21px;
  font-weight: 700;
}

.bloco__destaque {
  display: grid;
  gap: 6px;
  padding: 12px 14px;
  border-left: 4px solid var(--laranja);
  border-radius: 0 8px 8px 0;
  background: var(--laranja-fundo);
  font-size: 15px;
}

.bloco__foto-fonte {
  display: grid;
  gap: 2px;
  padding: 10px 12px;
  border-radius: 8px;
  background: var(--papel-2);
  font-size: 14px;
}

.bloco__foto-fonte a {
  justify-self: start;
  font-weight: 700;
}

.bloco__credito {
  color: var(--tinta-suave);
  font-size: 12.5px;
}

.bloco__aviso {
  color: var(--tinta-suave);
  font-size: 14px;
  font-style: italic;
}

.bloco__rodape {
  padding-top: 12px;
  border-top: 1px solid var(--linha);
  color: var(--tinta-suave);
  font-size: 14px;
}

.locais ul {
  display: grid;
  gap: 10px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.locais li {
  display: grid;
  grid-template-columns: minmax(200px, 1.2fr) auto 1.4fr;
  gap: 2px 14px;
  align-items: baseline;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--linha);
  font-size: 14px;
}

.locais__nome {
  font-weight: 700;
}

.locais__precisao {
  color: var(--tinta-suave);
  font-size: 12.5px;
  font-weight: 700;
}

.locais__coord {
  font-variant-numeric: tabular-nums;
}

.locais__fonte {
  grid-column: 1 / -1;
  color: var(--tinta-suave);
  font-size: 12.5px;
}

.ficha__estado {
  display: grid;
  gap: 16px;
  justify-items: start;
  margin-top: 28px;
  font-weight: 600;
}

.ficha__estado--erro {
  padding: 28px;
  border: 1px solid var(--laranja-borda);
  border-radius: var(--raio);
  background: var(--laranja-fundo);
}

@media (max-width: 760px) {
  .ficha {
    padding-top: 18px;
  }

  .ficha__cabecalho {
    flex-direction: column;
    gap: 14px;
  }

  .ficha__cabecalho h1,
  .ficha__titulo--longo {
    font-size: 30px !important;
  }

  .ficha__iniciar {
    width: 100%;
    min-height: 50px;
  }

  .ficha__blocos {
    grid-template-columns: 1fr;
  }

  .bloco {
    padding: 18px;
  }

  .ficha__foto {
    height: 220px;
  }

  .locais li {
    grid-template-columns: 1fr;
  }

  .sobre__cabecalho h2 {
    font-size: 24px;
  }
}
</style>
