<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { api, ErroDeApi } from '../api/cliente'
import { t } from '../i18n'
import type { Acompanhamento, Vistoria } from '../api/tipos'
import { formatarData } from '../lib/formato'
import { descreverMudancas, formatarPontos, textoDiferenca } from '../lib/vistoria'

const props = defineProps<{
  projetoId: string
  projetoNome: string
  /** Vistoria recém-salva (ou aberta por link): mostra "O que mudou nesta vistoria?". */
  vistoriaDestacada: number | null
  /** Pendência aberta a partir do cartão do mapa. */
  pendenciaDestacada: number | null
}>()

const emit = defineEmits<{ alterado: [] }>()

const dados = ref<Acompanhamento | null>(null)
const destacada = ref<Vistoria | null>(null)
const erro = ref<string | null>(null)
const confirmandoRestauracao = ref(false)
const mensagem = ref('')

const ultima = computed(() => dados.value?.historico[0] ?? null)
const vistoriasDoVisitante = computed(() => dados.value?.historico.filter((v) => !v.inicial).length ?? 0)
const rotaDaVistoria = { name: 'vistoria', params: { id: props.projetoId } }

async function carregar(): Promise<void> {
  erro.value = null
  try {
    const [acompanhamento, vistoria] = await Promise.all([
      api.acompanhamento(props.projetoId),
      props.vistoriaDestacada ? api.obterVistoria(props.projetoId, props.vistoriaDestacada).catch(() => null) : Promise.resolve(null),
    ])
    dados.value = acompanhamento
    destacada.value = vistoria
    if (props.pendenciaDestacada) {
      await nextTick()
      document.getElementById(`pendencia-${props.pendenciaDestacada}`)?.scrollIntoView({ block: 'center' })
      document.getElementById(`pendencia-${props.pendenciaDestacada}`)?.focus()
    } else if (vistoria) {
      await nextTick()
      // "Ver histórico" chega com #historico: mostra a linha da vistoria no histórico; senão, o resumo do que mudou.
      const alvo = window.location.hash === '#historico' ? 'historico' : 'o-que-mudou'
      document.getElementById(alvo)?.scrollIntoView({ block: 'start' })
    }
  } catch (e) {
    erro.value = e instanceof ErroDeApi ? e.message : t().acompanhamento.erroCarregar
  }
}

async function restaurar(): Promise<void> {
  try {
    await api.restaurarDemonstracao(props.projetoId)
    confirmandoRestauracao.value = false
    destacada.value = null
    mensagem.value = t().acompanhamento.restaurado(props.projetoNome)
    await carregar()
    emit('alterado')
  } catch (e) {
    mensagem.value = e instanceof ErroDeApi ? e.message : t().acompanhamento.erroRestaurar
  }
}

function resumoDasMudancas(v: Vistoria): string {
  if (!v.pendencias.length) return '—'
  const a = t().acompanhamento
  return v.pendencias.map((m) => `${m.acao === 'RESOLVIDA' ? a.resolvida : m.acao === 'MANTIDA' ? a.mantida : a.aberta}: ${m.titulo}`).join(' · ')
}

watch(() => [props.projetoId, props.vistoriaDestacada, props.pendenciaDestacada], carregar, { immediate: true })
</script>

<template>
  <section id="acompanhamento" class="acompanhamento" aria-labelledby="titulo-acompanhamento">
    <header class="acompanhamento__cabecalho">
      <div>
        <h2 id="titulo-acompanhamento">{{ t().acompanhamento.titulo }}</h2>
        <p class="selo-simulacao">{{ t().comum.selo }}</p>
      </div>
      <div class="acompanhamento__restaurar">
        <template v-if="!confirmandoRestauracao">
          <button type="button" class="botao botao--contorno botao--pequeno" @click="confirmandoRestauracao = true">{{ t().acompanhamento.restaurar }}</button>
        </template>
        <div v-else class="confirmacao" role="alertdialog" aria-labelledby="texto-confirmacao">
          <p id="texto-confirmacao">
            {{ t().acompanhamento.restaurarAntes }} <strong>{{ projetoNome }}</strong>{{ t().acompanhamento.restaurarDepois }}
          </p>
          <div>
            <button type="button" class="botao botao--primario botao--pequeno" @click="restaurar">{{ t().acompanhamento.restaurarConfirmar(projetoNome) }}</button>
            <button type="button" class="botao botao--texto" @click="confirmandoRestauracao = false">{{ t().comum.cancelar }}</button>
          </div>
        </div>
      </div>
    </header>
    <p v-if="mensagem" class="acompanhamento__mensagem" role="status">{{ mensagem }}</p>
    <p v-if="erro" class="acompanhamento__erro" role="alert">{{ erro }}</p>

    <template v-if="dados">
      <article v-if="destacada" id="o-que-mudou" class="mudou" tabindex="-1">
        <h3>{{ t().acompanhamento.oQueMudou }}</h3>
        <p class="mudou__meta">
          {{ t().acompanhamento.vistoriaDe(formatarData(destacada.dataVistoria)) }} · {{ destacada.etapaNome }}<template v-if="destacada.local"> · {{ destacada.local.nome }}</template>
        </p>
        <ul>
          <li v-for="frase in descreverMudancas(destacada)" :key="frase">{{ frase }}</li>
        </ul>
        <ul v-if="destacada.fotos.length" class="miniaturas" :aria-label="t().vistoria.fotosDaVistoria">
          <li v-for="(f, i) in destacada.fotos" :key="f.id">
            <a :href="f.url" target="_blank" rel="noopener"><img :src="f.url" :alt="t().acompanhamento.fotoAlt(i + 1, formatarData(destacada.dataVistoria))" loading="lazy" /></a>
          </li>
        </ul>
      </article>

      <div class="acompanhamento__grade">
        <article class="cartao-bloco">
          <h3>{{ t().acompanhamento.ultima }}</h3>
          <template v-if="ultima">
            <p class="cartao-bloco__data">{{ formatarData(ultima.dataVistoria) }}<span v-if="ultima.inicial" class="etiqueta">{{ t().acompanhamento.cenarioInicial }}</span></p>
            <p class="cartao-bloco__etapa">{{ ultima.etapaNome }}</p>
            <p v-if="ultima.local" class="cartao-bloco__local">{{ t().acompanhamento.local(ultima.local.nome) }}</p>
            <p class="cartao-bloco__medicao">
              <template v-if="ultima.inicial">{{ t().acompanhamento.medicaoDePartida(ultima.avancoMedido) }}</template>
              <template v-else>{{ ultima.avancoAnterior }}% → {{ ultima.avancoMedido }}% ({{ formatarPontos(ultima.evolucaoPontos) }})</template>
              · {{ textoDiferenca(ultima.diferencaPrevisto) }}
            </p>
            <p v-if="ultima.observacao" class="cartao-bloco__obs">“{{ ultima.observacao }}”</p>
          </template>
          <div v-if="vistoriasDoVisitante === 0" class="cartao-bloco__vazio">
            <p>{{ t().acompanhamento.nenhumaVistoria }}</p>
            <RouterLink :to="rotaDaVistoria" class="botao botao--primario botao--pequeno">{{ t().acompanhamento.iniciarPrimeira }}</RouterLink>
          </div>
        </article>

        <article class="cartao-bloco">
          <h3>{{ t().acompanhamento.pendenciasAbertas }} <span class="contagem">{{ dados.pendenciasAbertas.length }}</span></h3>
          <p v-if="!dados.pendenciasAbertas.length" class="cartao-bloco__vazio-texto">{{ t().acompanhamento.nenhumaPendencia }}</p>
          <ul v-else class="pendencias">
            <li
              v-for="p in dados.pendenciasAbertas"
              :id="`pendencia-${p.id}`"
              :key="p.id"
              class="pendencia"
              :class="{ 'pendencia--destacada': p.id === pendenciaDestacada }"
              tabindex="-1"
            >
              <p class="pendencia__titulo">{{ p.titulo }}<span v-if="p.exemplo" class="etiqueta">{{ t().acompanhamento.exemploFicticio }}</span></p>
              <p v-if="p.descricao" class="pendencia__descricao">{{ p.descricao }}</p>
              <p class="pendencia__meta">{{ t().acompanhamento.abertaEm(formatarData(p.abertaEm)) }}<template v-if="p.local"> · {{ p.local.nome }}</template></p>
              <RouterLink
                :to="{ name: 'vistoria', params: { id: projetoId }, query: p.local ? { local: String(p.local.id), pendencia: String(p.id) } : { pendencia: String(p.id) } }"
                class="pendencia__acao"
              >{{ t().acompanhamento.conferir }}</RouterLink>
            </li>
          </ul>
        </article>
      </div>

      <article class="cartao-bloco">
        <h3>{{ t().acompanhamento.avancoFisico }}</h3>
        <p class="cartao-bloco__nota">{{ t().acompanhamento.notaFisico }}</p>
        <ul class="etapas">
          <li v-for="e in dados.etapas" :key="e.id" class="etapa">
            <div class="etapa__topo">
              <span class="etapa__nome">{{ e.nome }}</span>
              <span class="etapa__valores">{{ t().acompanhamento.deXPrevistos(e.avancoAtual, e.avancoPrevisto) }} · {{ formatarPontos(e.diferencaPontos) }}</span>
            </div>
            <div class="etapa__trilho" role="progressbar" :aria-valuenow="e.avancoAtual" aria-valuemin="0" aria-valuemax="100" :aria-label="t().acompanhamento.ariaFisico(e.nome)">
              <div class="etapa__previsto" :style="{ width: `${e.avancoPrevisto}%` }"></div>
              <div class="etapa__atual" :style="{ width: `${e.avancoAtual}%` }"></div>
            </div>
            <p class="etapa__meta">{{ t().acompanhamento.ultimaMedicao(formatarData(e.ultimaMedicao)) }}<template v-if="e.local"> · {{ e.local.nome }}</template></p>
          </li>
        </ul>
      </article>

      <article id="historico" class="cartao-bloco cartao-bloco--historico" tabindex="-1">
        <h3>{{ t().acompanhamento.historico }}</h3>
        <div class="tabela-rolagem">
          <table class="tabela">
            <caption class="visualmente-oculto">{{ t().acompanhamento.legendaTabela }}</caption>
            <thead>
              <tr>
                <th scope="col">{{ t().acompanhamento.colData }}</th>
                <th scope="col">{{ t().acompanhamento.colEtapa }}</th>
                <th scope="col">{{ t().acompanhamento.colAvanco }}</th>
                <th scope="col">{{ t().acompanhamento.colPendencias }}</th>
                <th scope="col">{{ t().acompanhamento.colObservacao }}</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="v in dados.historico" :key="v.id" :class="{ 'tabela__nova': v.id === vistoriaDestacada }">
                <td>{{ formatarData(v.dataVistoria) }}<span v-if="v.inicial" class="etiqueta">{{ t().acompanhamento.cenarioInicial }}</span></td>
                <td>{{ v.etapaNome }}<span v-if="v.local" class="tabela__sub">{{ v.local.nome }}</span></td>
                <td class="tabela__numero">
                  <template v-if="v.inicial">{{ v.avancoMedido }}%</template>
                  <template v-else>{{ v.avancoAnterior }}% → {{ v.avancoMedido }}%</template>
                  <span class="tabela__sub">{{ t().acompanhamento.doPrevisto(formatarPontos(v.diferencaPrevisto)) }}</span>
                </td>
                <td>{{ resumoDasMudancas(v) }}</td>
                <td>
                  {{ v.observacao || (v.fotos.length ? '' : '—') }}
                  <span v-if="v.fotos.length" class="tabela__fotos">
                    <a v-for="(f, i) in v.fotos" :key="f.id" :href="f.url" target="_blank" rel="noopener">
                      <img :src="f.url" :alt="t().acompanhamento.fotoAlt(i + 1, formatarData(v.dataVistoria))" loading="lazy" width="48" height="48" />
                    </a>
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </article>
    </template>
  </section>
</template>

<style scoped>
.acompanhamento {
  display: grid;
  gap: 18px;
  scroll-margin-top: calc(var(--altura-cabecalho) + 16px);
}

.acompanhamento__cabecalho {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}

.acompanhamento__cabecalho h2 {
  font-size: 30px;
}

.selo-simulacao {
  display: inline-block;
  margin-top: 8px;
  padding: 3px 12px;
  border: 1px dashed var(--alerta);
  border-radius: 999px;
  background: var(--alerta-fundo);
  color: var(--alerta-tinta);
  font-size: 12.5px;
  font-weight: 700;
}

.confirmacao {
  display: grid;
  gap: 8px;
  max-width: 460px;
  padding: 12px 14px;
  border: 1px solid var(--laranja-borda);
  border-radius: 10px;
  background: var(--laranja-fundo);
  font-size: 14px;
}

.confirmacao div {
  display: flex;
  align-items: center;
  gap: 10px;
}

.botao--pequeno {
  min-height: 38px;
  padding: 0 14px;
  font-size: 14px;
}

.acompanhamento__mensagem {
  color: var(--sucesso);
  font-weight: 600;
}

.acompanhamento__erro {
  color: var(--alerta);
  font-weight: 600;
}

.mudou {
  padding: 18px 22px;
  border: 2px solid var(--sucesso);
  border-radius: var(--raio);
  background: var(--sucesso-fundo);
  scroll-margin-top: calc(var(--altura-cabecalho) + 16px);
}

.mudou h3 {
  font-size: 21px;
}

.mudou__meta {
  margin-top: 4px;
  color: var(--tinta-suave);
  font-size: 14px;
  font-weight: 600;
}

.mudou ul {
  display: grid;
  gap: 4px;
  margin: 12px 0 0;
  padding-left: 20px;
  font-size: 16px;
}

.mudou__rodape {
  margin-top: 10px;
  color: var(--tinta-suave);
  font-size: 13px;
}

.acompanhamento__grade {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.cartao-bloco {
  display: grid;
  align-content: start;
  gap: 8px;
  padding: 20px 22px;
  border: 1px solid var(--linha);
  border-radius: var(--raio);
  background: var(--superficie);
}

.cartao-bloco h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 19px;
}

.contagem {
  display: inline-grid;
  place-items: center;
  min-width: 24px;
  height: 24px;
  padding: 0 6px;
  border-radius: 999px;
  background: var(--papel-2);
  font-size: 13px;
}

.cartao-bloco__data {
  color: var(--laranja-tinta);
  font-size: 18px;
  font-weight: 800;
}

.cartao-bloco__etapa {
  font-weight: 700;
}

.cartao-bloco__local,
.cartao-bloco__medicao {
  color: var(--tinta-suave);
  font-size: 14.5px;
}

.cartao-bloco__obs {
  font-style: italic;
}

.cartao-bloco__vazio {
  display: grid;
  justify-items: start;
  gap: 8px;
  margin-top: 6px;
  padding-top: 10px;
  border-top: 1px solid var(--linha);
  color: var(--tinta-suave);
  font-size: 14px;
}

.cartao-bloco__vazio-texto {
  color: var(--tinta-suave);
}

.etiqueta {
  display: inline-block;
  margin-left: 8px;
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--papel-2);
  color: var(--tinta-suave);
  font-size: 11.5px;
  font-weight: 700;
  vertical-align: middle;
}

.pendencias {
  display: grid;
  gap: 10px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.pendencia {
  display: grid;
  gap: 3px;
  padding: 10px 12px;
  border-left: 4px solid var(--alerta);
  border-radius: 0 8px 8px 0;
  background: var(--alerta-fundo);
}

.pendencia--destacada {
  outline: 3px solid var(--laranja-forte);
  outline-offset: 2px;
}

.pendencia__titulo {
  font-weight: 700;
}

.pendencia__descricao {
  font-size: 14.5px;
}

.pendencia__meta {
  color: var(--tinta-suave);
  font-size: 13px;
}

.pendencia__acao {
  justify-self: start;
  color: var(--laranja-tinta);
  font-size: 14px;
  font-weight: 700;
}

.etapas {
  display: grid;
  gap: 14px;
  margin: 4px 0 0;
  padding: 0;
  list-style: none;
}

.etapa__topo {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 14.5px;
}

.etapa__nome {
  font-weight: 700;
}

.etapa__valores {
  color: var(--tinta-suave);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.etapa__trilho {
  position: relative;
  height: 12px;
  margin-top: 6px;
  overflow: hidden;
  border-radius: 999px;
  background: var(--trilho);
}

.etapa__previsto,
.etapa__atual {
  position: absolute;
  inset: 0 auto 0 0;
  border-radius: 999px;
}

.etapa__previsto {
  background: var(--laranja-borda);
}

.etapa__atual {
  background: var(--laranja);
  transition: width 0.6s cubic-bezier(0.22, 1, 0.36, 1);
}

.etapa__meta {
  margin-top: 4px;
  color: var(--tinta-suave);
  font-size: 12.5px;
}

.tabela-rolagem {
  max-height: 360px;
  overflow: auto;
}

.tabela {
  width: 100%;
  border-collapse: collapse;
  font-size: 14px;
}

.tabela th {
  position: sticky;
  top: 0;
  padding: 8px 10px;
  background: var(--superficie);
  border-bottom: 2px solid var(--linha-forte);
  color: var(--tinta-suave);
  font-size: 12.5px;
  text-align: left;
}

.tabela td {
  padding: 10px;
  border-bottom: 1px solid var(--linha);
  vertical-align: top;
}

.tabela__numero {
  font-weight: 800;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.tabela__sub {
  display: block;
  color: var(--tinta-suave);
  font-size: 12.5px;
  font-weight: 500;
}

.tabela__nova {
  background: var(--sucesso-fundo);
}

.cartao-bloco__nota {
  margin-top: -4px;
  color: var(--tinta-suave);
  font-size: 13.5px;
}

.cartao-bloco--historico {
  scroll-margin-top: calc(var(--altura-cabecalho) + 16px);
}

.cartao-bloco--historico:focus {
  outline: none;
}

.miniaturas {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 4px 0 0;
  padding: 0;
  list-style: none;
}

.miniaturas img {
  width: 88px;
  height: 88px;
  object-fit: cover;
  border-radius: 8px;
}

.tabela__fotos {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 4px;
}

.tabela__fotos img {
  width: 48px;
  height: 48px;
  object-fit: cover;
  border-radius: 6px;
}

@media (max-width: 760px) {
  .acompanhamento__grade {
    grid-template-columns: 1fr;
  }

  .acompanhamento__cabecalho {
    flex-direction: column;
  }
}
</style>
