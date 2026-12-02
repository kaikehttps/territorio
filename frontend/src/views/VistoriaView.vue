<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api, ErroDeApi } from '../api/cliente'
import type { Acompanhamento, Decisao, ProjetoDetalhe, Vistoria } from '../api/tipos'
import { t } from '../i18n'
import { LIMITE_DE_FOTOS, prepararFoto, type FotoPreparada } from '../lib/fotos'
import { formatarData, hojeIso } from '../lib/formato'
import { erroDaData, erroDoAvanco, lerAvanco, lerDataBrasileira, mascararData, textoDoAvanco } from '../lib/vistoria'
import { escolherProjeto, mapaStore } from '../stores/mapaStore'

const props = defineProps<{ id: string }>()
const rota = useRoute()
const router = useRouter()

const projeto = ref<ProjetoDetalhe | null>(null)
const acompanhamento = ref<Acompanhamento | null>(null)
const carregando = ref(true)
const erroDeCarga = ref<string | null>(null)

const hoje = hojeIso()
const dataDigitada = ref(formatarData(hoje))
const localId = ref<number | null>(null)
const alterandoLocal = ref(false)
const etapaId = ref('')
const avancoDigitado = ref('')
const observacao = ref('')
const decisoes = ref<Record<number, { decisao: Decisao | ''; nota: string }>>({})
const novas = ref<Array<{ chave: number; titulo: string; descricao: string }>>([])
const fotos = ref<FotoPreparada[]>([])
const fotoAmpliada = ref<FotoPreparada | null>(null)
const pendenciasAbertas = ref(false)
const observacaoAberta = ref(false)

const tocados = ref({ data: false, etapa: false, avanco: false, local: false })
const tentouSalvar = ref(false)
const salvando = ref(false)
const erroAoSalvar = ref<string | null>(null)
const mensagemFotos = ref('')
const salva = ref<Vistoria | null>(null)

const campoLocal = ref<HTMLSelectElement | null>(null)
const campoData = ref<HTMLInputElement | null>(null)
const campoEtapa = ref<HTMLSelectElement | null>(null)
const campoAvanco = ref<HTMLInputElement | null>(null)
const confirmacao = ref<HTMLElement | null>(null)
const dialogo = ref<HTMLDialogElement | null>(null)

const locaisDocumentados = computed(() => projeto.value?.locais.filter((l) => l.precisao !== 'MUNICIPAL') ?? [])
const local = computed(() => locaisDocumentados.value.find((l) => l.id === localId.value) ?? null)
const etapas = computed(() => acompanhamento.value?.etapas ?? [])
const etapasDoLocal = computed(() => etapas.value.filter((e) => e.local?.id === localId.value))
const outrasEtapas = computed(() => etapas.value.filter((e) => e.local?.id !== localId.value))
const etapa = computed(() => etapas.value.find((e) => e.id === etapaId.value) ?? null)
const avanco = computed(() => lerAvanco(avancoDigitado.value))

/** Só as pendências abertas deste local: são as que a visita pode conferir. */
const pendencias = computed(() => (acompanhamento.value?.pendenciasAbertas ?? []).filter((p) => p.local?.id === localId.value))
const novasValidas = computed(() => novas.value.filter((n) => n.titulo.trim()))

const erroLocal = computed(() => (local.value ? null : t().vistoria.erroLocal))
const erroData = computed(() => erroDaData(dataDigitada.value, hoje))
const erroEtapa = computed(() => (etapa.value ? null : t().vistoria.erroEtapa))
const erroAvanco = computed(() => erroDoAvanco(avancoDigitado.value, etapa.value?.avancoAtual ?? null))
const novaSemTitulo = computed(() => novas.value.some((n) => !n.titulo.trim()))

const mostrar = (campo: keyof typeof tocados.value) => tentouSalvar.value || tocados.value[campo]
/** O erro do avanço aparece enquanto se digita, mas "vazio" só depois de sair do campo. */
const erroAvancoVisivel = computed(() => (avancoDigitado.value.trim() !== '' || mostrar('avanco') ? erroAvanco.value : null))
const linhaDoAvanco = computed(() => (etapa.value && avanco.value !== null && !erroAvanco.value ? textoDoAvanco(avanco.value - etapa.value.avancoAtual) : ''))

const resumoDasFotos = computed(() => {
  const partes: string[] = []
  if (observacao.value.trim()) partes.push(t().vistoria.comObservacao)
  if (fotos.value.length) partes.push(t().vistoria.fotos(fotos.value.length))
  return partes.join(' · ')
})

const fraseDeConfirmacao = computed(() => {
  const v = salva.value
  if (!v) return ''
  return t().vistoria.confirmacao(formatarData(v.dataVistoria), v.local?.nome ?? projeto.value?.nome ?? '', v.etapaNome, v.avancoMedido, textoDoAvanco(v.evolucaoPontos).toLowerCase())
})

async function carregar(): Promise<void> {
  carregando.value = true
  erroDeCarga.value = null
  try {
    const [p, a] = await Promise.all([api.obterProjeto(props.id), api.acompanhamento(props.id)])
    projeto.value = p
    acompanhamento.value = a
    document.title = `${t().vistoria.tituloDaPagina(p.nome)} · Território · Quanta`
    prepararFormulario()
  } catch (e) {
    erroDeCarga.value = e instanceof ErroDeApi && e.status === 404 ? t().vistoria.projetoNaoEncontrado : e instanceof ErroDeApi ? e.message : t().vistoria.erroCarga
  } finally {
    carregando.value = false
  }
}

/** Projeto e local chegam pelo link (do mapa, da ficha ou do seletor). Sem local válido, o formulário pede um. */
function prepararFormulario(): void {
  const pedido = rota.query.local ? Number(rota.query.local) : null
  const doLink = locaisDocumentados.value.find((l) => l.id === pedido) ?? null
  localId.value = doLink?.id ?? null
  alterandoLocal.value = !doLink
  etapaId.value = ''
  avancoDigitado.value = ''
  observacao.value = ''
  dataDigitada.value = formatarData(hoje)
  decisoes.value = Object.fromEntries((acompanhamento.value?.pendenciasAbertas ?? []).map((x) => [x.id, { decisao: '' as const, nota: '' }]))
  novas.value = []
  limparFotos()
  tocados.value = { data: false, etapa: false, avanco: false, local: false }
  tentouSalvar.value = false
  erroAoSalvar.value = null
  salva.value = null
}

// Ao trocar de local, a etapa escolhida só continua se for daquele local; o link acompanha a troca.
watch(localId, (novo, antigo) => {
  if (antigo === undefined || novo === antigo) return
  if (etapa.value && etapa.value.local && etapa.value.local.id !== novo) etapaId.value = ''
  if (novo !== null) {
    void router.replace({ query: { ...rota.query, local: String(novo) } })
    alterandoLocal.value = false
  }
})

function aoDigitarData(e: Event): void {
  const campo = e.target as HTMLInputElement
  dataDigitada.value = mascararData(campo.value)
  campo.value = dataDigitada.value
}

function alternarDecisao(pendenciaId: number, decisao: Decisao): void {
  const atual = decisoes.value[pendenciaId]
  if (!atual) return
  // Tocar de novo na opção marcada volta a "não avaliada" (a pendência continua aberta).
  atual.decisao = atual.decisao === decisao ? '' : decisao
}

let proximaChave = 1
async function adicionarPendencia(): Promise<void> {
  const chave = proximaChave++
  novas.value.push({ chave, titulo: '', descricao: '' })
  await nextTick()
  document.getElementById(`nova-titulo-${chave}`)?.focus()
}

async function aoEscolherFotos(e: Event): Promise<void> {
  const campo = e.target as HTMLInputElement
  const escolhidas = Array.from(campo.files ?? [])
  campo.value = ''
  const vagas = LIMITE_DE_FOTOS - fotos.value.length
  if (escolhidas.length > vagas) mensagemFotos.value = t().vistoria.limiteFotos(LIMITE_DE_FOTOS, escolhidas.length - Math.max(0, vagas))
  else mensagemFotos.value = ''
  for (const arquivo of escolhidas.slice(0, Math.max(0, vagas))) {
    fotos.value.push(await prepararFoto(arquivo))
  }
}

function removerFoto(chave: string): void {
  const foto = fotos.value.find((f) => f.chave === chave)
  if (foto) URL.revokeObjectURL(foto.previa)
  fotos.value = fotos.value.filter((f) => f.chave !== chave)
  mensagemFotos.value = t().vistoria.fotoRemovida
}

function ampliar(foto: FotoPreparada): void {
  fotoAmpliada.value = foto
  void nextTick(() => dialogo.value?.showModal())
}

function limparFotos(): void {
  fotos.value.forEach((f) => URL.revokeObjectURL(f.previa))
  fotos.value = []
  mensagemFotos.value = ''
}

async function focarPrimeiroErro(): Promise<void> {
  await nextTick()
  if (erroLocal.value) return campoLocal.value?.focus()
  if (erroData.value) return campoData.value?.focus()
  if (erroEtapa.value) return campoEtapa.value?.focus()
  if (erroAvanco.value) return campoAvanco.value?.focus()
  if (novaSemTitulo.value) {
    pendenciasAbertas.value = true
    await nextTick()
    const vazia = novas.value.find((n) => !n.titulo.trim())
    if (vazia) document.getElementById(`nova-titulo-${vazia.chave}`)?.focus()
  }
}

async function salvar(): Promise<void> {
  tentouSalvar.value = true
  erroAoSalvar.value = null
  if (erroLocal.value || erroData.value || erroEtapa.value || erroAvanco.value || novaSemTitulo.value || avanco.value === null) {
    await focarPrimeiroErro()
    return
  }
  salvando.value = true
  try {
    const idsDoLocal = new Set(pendencias.value.map((p) => p.id))
    salva.value = await api.registrarVistoria(
      props.id,
      {
        dataVistoria: lerDataBrasileira(dataDigitada.value)!,
        etapaId: etapaId.value,
        localId: localId.value,
        avancoMedido: avanco.value,
        observacao: observacao.value.trim(),
        // Pendência sem avaliação não é enviada: continua aberta.
        pendencias: Object.entries(decisoes.value)
          .filter(([id, d]) => d.decisao && idsDoLocal.has(Number(id)))
          .map(([id, d]) => ({ pendenciaId: Number(id), decisao: d.decisao as Decisao, nota: d.nota.trim() })),
        novasPendencias: novasValidas.value.map((n) => ({ titulo: n.titulo.trim(), descricao: n.descricao.trim(), localId: localId.value })),
      },
      fotos.value.map((f) => f.arquivo),
      fotos.value.map((f) => f.nome),
    )
    limparFotos()
    // O mapa reabre neste local, com a ficha aberta.
    escolherProjeto(props.id, localId.value)
    mapaStore.painelAberto = true
    await nextTick()
    confirmacao.value?.focus()
    window.scrollTo({ top: 0 })
  } catch (e) {
    erroAoSalvar.value = e instanceof ErroDeApi ? e.message : t().vistoria.erroSalvar
  } finally {
    salvando.value = false
  }
}

async function registrarOutra(): Promise<void> {
  await carregar()
}

function voltarAoMapa(): void {
  void router.push({ name: 'mapa' })
}

onBeforeUnmount(limparFotos)
watch(() => props.id, carregar, { immediate: true })
</script>

<template>
  <div class="vistoria">
    <p v-if="carregando" class="vistoria__estado" role="status">{{ t().vistoria.carregando }}</p>
    <div v-else-if="erroDeCarga || !projeto || !acompanhamento" class="vistoria__estado vistoria__estado--erro" role="alert">
      <p>{{ erroDeCarga }}</p>
      <RouterLink to="/simular-vistoria" class="botao botao--primario">{{ t().vistoria.escolherProjeto }}</RouterLink>
    </div>

    <!-- Depois de salvar: uma frase com o local e o avanço gravado, e os dois caminhos possíveis. -->
    <section v-else-if="salva" ref="confirmacao" class="confirmacao" tabindex="-1" aria-labelledby="titulo-confirmacao">
      <div class="confirmacao__icone" aria-hidden="true">
        <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="m5 12.5 4.5 4.5L19 7.5" /></svg>
      </div>
      <h1 id="titulo-confirmacao">{{ t().vistoria.salva }}</h1>
      <p class="confirmacao__frase">{{ fraseDeConfirmacao }}</p>
      <p class="confirmacao__selo">{{ t().comum.selo }}</p>
      <div class="confirmacao__acoes">
        <RouterLink
          class="botao botao--primario"
          :to="{ name: 'projeto', params: { id }, query: { vistoria: String(salva.id) }, hash: '#historico' }"
        >
          {{ t().vistoria.verHistorico }}
        </RouterLink>
        <button type="button" class="botao botao--contorno" @click="voltarAoMapa">{{ t().vistoria.voltarAoMapa }}</button>
      </div>
      <button type="button" class="botao botao--texto" @click="registrarOutra">{{ t().vistoria.registrarOutra }}</button>
    </section>

    <form v-else class="formulario" novalidate @submit.prevent="salvar">
      <header class="formulario__cabecalho">
        <div class="formulario__titulo">
          <h1>{{ t().vistoria.titulo }}</h1>
          <span class="selo" :title="t().comum.selo">{{ t().vistoria.selo }}<span class="visualmente-oculto"> · {{ t().comum.selo }}</span></span>
        </div>
        <p class="formulario__projeto">{{ projeto.nome }}</p>

        <p v-if="local && !alterandoLocal" class="formulario__local">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor" aria-hidden="true">
            <path d="M12 2.5a6.5 6.5 0 0 0-6.5 6.5c0 4.7 5.3 10.6 6.1 11.5a.5.5 0 0 0 .8 0c.8-.9 6.1-6.8 6.1-11.5A6.5 6.5 0 0 0 12 2.5Zm0 8.8a2.3 2.3 0 1 1 0-4.6 2.3 2.3 0 0 1 0 4.6Z" />
          </svg>
          <span>{{ local.nome }}</span>
          <span aria-hidden="true">·</span>
          <button type="button" class="link" @click="alterandoLocal = true">{{ t().vistoria.alterar }}<span class="visualmente-oculto"> {{ t().vistoria.alterarLocal }}</span></button>
        </p>
        <div v-else class="campo">
          <label for="campo-local">{{ t().vistoria.local }}</label>
          <select
            id="campo-local"
            ref="campoLocal"
            v-model="localId"
            :aria-invalid="mostrar('local') && !!erroLocal"
            :aria-describedby="mostrar('local') && erroLocal ? 'erro-local' : undefined"
            @blur="tocados.local = true"
          >
            <option :value="null" disabled>{{ t().vistoria.selecioneLocal }}</option>
            <option v-for="l in locaisDocumentados" :key="l.id" :value="l.id">
              {{ l.nome }}{{ l.precisao === 'APROXIMADA' ? ` ${t().vistoria.aproximado}` : '' }}
            </option>
          </select>
          <p v-if="mostrar('local') && erroLocal" id="erro-local" class="campo__erro">{{ erroLocal }}</p>
        </div>
      </header>

      <div class="campo">
        <label for="campo-data">{{ t().vistoria.data }}</label>
        <input
          id="campo-data"
          ref="campoData"
          :value="dataDigitada"
          type="text"
          inputmode="numeric"
          autocomplete="off"
          :placeholder="t().comum.placeholderData"
          maxlength="10"
          class="campo__curto"
          :aria-invalid="mostrar('data') && !!erroData"
          :aria-describedby="mostrar('data') && erroData ? 'erro-data' : undefined"
          @input="aoDigitarData"
          @blur="tocados.data = true"
        />
        <p v-if="mostrar('data') && erroData" id="erro-data" class="campo__erro">{{ erroData }}</p>
      </div>

      <div class="campo">
        <label for="campo-etapa">{{ t().vistoria.etapa }}</label>
        <select
          id="campo-etapa"
          ref="campoEtapa"
          v-model="etapaId"
          :aria-invalid="mostrar('etapa') && !!erroEtapa"
          :aria-describedby="mostrar('etapa') && erroEtapa ? 'erro-etapa' : undefined"
          @blur="tocados.etapa = true"
        >
          <option value="" disabled>{{ t().vistoria.selecioneEtapa }}</option>
          <optgroup v-if="etapasDoLocal.length" :label="local ? t().vistoria.nesteLocal : t().vistoria.etapas">
            <option v-for="e in etapasDoLocal" :key="e.id" :value="e.id">{{ e.nome }}</option>
          </optgroup>
          <optgroup v-if="outrasEtapas.length" :label="etapasDoLocal.length ? t().vistoria.outrosLocais : t().vistoria.etapasDoProjeto">
            <option v-for="e in outrasEtapas" :key="e.id" :value="e.id">{{ e.nome }}</option>
          </optgroup>
        </select>
        <p v-if="mostrar('etapa') && erroEtapa" id="erro-etapa" class="campo__erro">{{ erroEtapa }}</p>
      </div>

      <div class="campo">
        <label for="campo-avanco">{{ t().vistoria.avanco }}</label>
        <div class="campo__avanco">
          <input
            id="campo-avanco"
            ref="campoAvanco"
            v-model="avancoDigitado"
            type="text"
            inputmode="numeric"
            autocomplete="off"
            maxlength="3"
            :aria-invalid="!!erroAvancoVisivel"
            :aria-describedby="['ajuda-avanco', erroAvancoVisivel ? 'erro-avanco' : linhaDoAvanco ? 'linha-avanco' : ''].join(' ').trim()"
            @blur="tocados.avanco = true"
          />
          <span class="campo__sufixo" aria-hidden="true">%</span>
        </div>
        <p v-if="etapa" id="ajuda-avanco" class="campo__ajuda">{{ t().vistoria.anteriorPrevisto(etapa.avancoAtual, etapa.avancoPrevisto) }}</p>
        <p v-if="erroAvancoVisivel" id="erro-avanco" class="campo__erro" aria-live="polite">{{ erroAvancoVisivel }}</p>
        <p v-else-if="linhaDoAvanco" id="linha-avanco" class="campo__linha" aria-live="polite">{{ linhaDoAvanco }}</p>
      </div>

      <!-- Categorias abertas sob demanda, como no Diário de Obra. -->
      <section class="sanfona">
        <h2>
          <button type="button" class="sanfona__botao" :aria-expanded="pendenciasAbertas" aria-controls="sanfona-pendencias" @click="pendenciasAbertas = !pendenciasAbertas">
            <span class="sanfona__textos">
              <span>{{ t().vistoria.pendencias(pendencias.length) }}</span>
              <span v-if="novasValidas.length" class="sanfona__resumo">{{ t().vistoria.novas(novasValidas.length) }}</span>
            </span>
            <svg class="sanfona__seta" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6" /></svg>
          </button>
        </h2>
        <div v-show="pendenciasAbertas" id="sanfona-pendencias" class="sanfona__conteudo">
          <p v-if="!pendencias.length" class="sanfona__vazio">{{ t().vistoria.semPendencias }}</p>
          <ul v-else class="pendencias">
            <li v-for="p in pendencias" :key="p.id" class="pendencia">
              <p class="pendencia__titulo">{{ p.titulo }}</p>
              <p v-if="p.descricao" class="pendencia__descricao">{{ p.descricao }}</p>
              <div class="pendencia__opcoes" role="group" :aria-label="t().vistoria.situacaoDe(p.titulo)">
                <button type="button" :aria-pressed="decisoes[p.id]?.decisao === 'MANTER'" @click="alternarDecisao(p.id, 'MANTER')">{{ t().vistoria.manter }}</button>
                <button type="button" :aria-pressed="decisoes[p.id]?.decisao === 'RESOLVER'" @click="alternarDecisao(p.id, 'RESOLVER')">{{ t().vistoria.resolver }}</button>
              </div>
              <p class="pendencia__estado">
                {{ decisoes[p.id]?.decisao === 'RESOLVER' ? t().vistoria.estadoResolver : decisoes[p.id]?.decisao === 'MANTER' ? t().vistoria.estadoManter : t().vistoria.estadoNaoAvaliada(formatarData(p.abertaEm)) }}
              </p>
              <div v-if="decisoes[p.id]?.decisao" class="campo campo--compacto">
                <label :for="`nota-${p.id}`">{{ t().vistoria.oQueFoiConferido }} <span class="opcional">{{ t().vistoria.opcional }}</span></label>
                <input :id="`nota-${p.id}`" v-model="decisoes[p.id]!.nota" type="text" maxlength="240" />
              </div>
            </li>
          </ul>

          <div v-for="(n, i) in novas" :key="n.chave" class="nova">
            <div class="campo campo--compacto">
              <label :for="`nova-titulo-${n.chave}`">{{ t().vistoria.novaPendencia(novas.length > 1 ? i + 1 : null) }}</label>
              <input
                :id="`nova-titulo-${n.chave}`"
                v-model="n.titulo"
                type="text"
                maxlength="120"
                :placeholder="t().vistoria.exemploTitulo"
                :aria-invalid="tentouSalvar && !n.titulo.trim()"
              />
              <p v-if="tentouSalvar && !n.titulo.trim()" class="campo__erro">{{ t().vistoria.semTitulo }}</p>
            </div>
            <div class="campo campo--compacto">
              <label :for="`nova-descricao-${n.chave}`">{{ t().vistoria.descricao }} <span class="opcional">{{ t().vistoria.opcional }}</span></label>
              <input :id="`nova-descricao-${n.chave}`" v-model="n.descricao" type="text" maxlength="300" />
            </div>
            <button type="button" class="link" @click="novas.splice(i, 1)">{{ t().vistoria.remover }}<span class="visualmente-oculto"> {{ t().vistoria.removerNova(i + 1) }}</span></button>
          </div>

          <button v-if="novas.length < 5" type="button" class="botao botao--contorno sanfona__adicionar" @click="adicionarPendencia">{{ t().vistoria.adicionarPendencia }}</button>
        </div>
      </section>

      <section class="sanfona">
        <h2>
          <button type="button" class="sanfona__botao" :aria-expanded="observacaoAberta" aria-controls="sanfona-observacao" @click="observacaoAberta = !observacaoAberta">
            <span class="sanfona__textos">
              <span>{{ t().vistoria.observacaoEFotos }}</span>
              <span v-if="resumoDasFotos" class="sanfona__resumo">{{ resumoDasFotos }}</span>
            </span>
            <svg class="sanfona__seta" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6" /></svg>
          </button>
        </h2>
        <div v-show="observacaoAberta" id="sanfona-observacao" class="sanfona__conteudo">
          <div class="campo campo--compacto">
            <label for="campo-observacao">{{ t().vistoria.observacao }}</label>
            <textarea id="campo-observacao" v-model="observacao" rows="3" maxlength="500" aria-describedby="contador-observacao"></textarea>
            <p id="contador-observacao" class="campo__ajuda campo__contador">{{ observacao.length }}/500</p>
          </div>

          <ul v-if="fotos.length" class="fotos" :aria-label="t().vistoria.fotosDaVistoria">
            <li v-for="(f, i) in fotos" :key="f.chave" class="foto">
              <button type="button" class="foto__previa" @click="ampliar(f)">
                <img :src="f.previa" :alt="t().vistoria.foto(i + 1)" />
                <span class="visualmente-oculto">{{ t().vistoria.ampliarFoto(i + 1) }}</span>
              </button>
              <button type="button" class="foto__remover" @click="removerFoto(f.chave)">{{ t().vistoria.remover }}<span class="visualmente-oculto"> {{ t().vistoria.removerFoto(i + 1) }}</span></button>
            </li>
          </ul>
          <p class="campo__ajuda" role="status">{{ mensagemFotos }}</p>

          <input
            id="campo-fotos"
            class="visualmente-oculto"
            type="file"
            accept="image/jpeg,image/png,image/webp"
            multiple
            :disabled="fotos.length >= LIMITE_DE_FOTOS"
            @change="aoEscolherFotos"
          />
          <label for="campo-fotos" class="botao botao--contorno sanfona__adicionar" :class="{ desativado: fotos.length >= LIMITE_DE_FOTOS }">
            {{ t().vistoria.adicionarFotos }}
          </label>
          <p class="campo__ajuda">{{ t().vistoria.deLimite(fotos.length, LIMITE_DE_FOTOS) }}</p>
        </div>
      </section>

      <div class="formulario__salvar">
        <p v-if="erroAoSalvar" class="campo__erro" role="alert">{{ erroAoSalvar }}</p>
        <button type="submit" class="botao botao--primario" :disabled="salvando">{{ salvando ? t().vistoria.salvando : t().vistoria.salvar }}</button>
      </div>
    </form>

    <dialog ref="dialogo" class="ampliada" :aria-label="t().vistoria.fotoAmpliada" @close="fotoAmpliada = null" @click.self="dialogo?.close()">
      <img v-if="fotoAmpliada" :src="fotoAmpliada.previa" :alt="t().vistoria.fotoAmpliada" />
      <form method="dialog"><button class="botao botao--contorno">{{ t().comum.fechar }}</button></form>
    </dialog>
  </div>
</template>

<style scoped>
.vistoria {
  max-width: 640px;
  margin: 0 auto;
  padding: 24px var(--margem) 32px;
}

.vistoria__estado {
  display: grid;
  gap: 16px;
  justify-items: start;
  padding: 24px 0;
  color: var(--tinta-suave);
  font-weight: 600;
}

.vistoria__estado--erro {
  color: var(--laranja-tinta);
}

/* ---------- Formulário ---------- */
.formulario {
  display: grid;
  gap: 22px;
}

.formulario__cabecalho {
  display: grid;
  gap: 6px;
  padding-bottom: 18px;
  border-bottom: 1px solid var(--linha);
}

.formulario__titulo {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.formulario__titulo h1 {
  font-size: 28px;
}

.selo {
  padding: 3px 10px;
  border-radius: 999px;
  background: var(--destaque-fundo);
  color: var(--destaque-texto);
  font-size: 12.5px;
  font-weight: 700;
  letter-spacing: 0.01em;
}

.formulario__projeto {
  color: var(--tinta-suave);
  font-weight: 700;
}

.formulario__local {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  font-size: 17px;
  font-weight: 800;
}

.formulario__local svg {
  color: var(--laranja);
}

.link {
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  padding: 0 4px;
  border: 0;
  background: none;
  color: var(--laranja-tinta);
  font-size: 15px;
  font-weight: 700;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.campo {
  display: grid;
  gap: 6px;
}

.campo label {
  font-weight: 700;
}

.campo input,
.campo select,
.campo textarea {
  width: 100%;
  min-height: 48px;
  padding: 10px 12px;
  border: 1.5px solid var(--linha-forte);
  border-radius: 10px;
  background: var(--superficie);
  font-size: 16px; /* 16 px evita o zoom automático do iOS ao focar */
}

.campo textarea {
  resize: vertical;
  line-height: 1.45;
}

.campo input:focus-visible,
.campo select:focus-visible,
.campo textarea:focus-visible {
  outline: 3px solid var(--laranja-forte);
  outline-offset: 1px;
  border-color: var(--laranja-forte);
}

.campo [aria-invalid='true'] {
  border-color: var(--alerta);
}

.campo__curto {
  max-width: 200px;
}

.campo__avanco {
  position: relative;
  max-width: 140px;
}

.campo__avanco input {
  padding-right: 36px;
  font-size: 18px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.campo__sufixo {
  position: absolute;
  right: 14px;
  top: 50%;
  transform: translateY(-50%);
  color: var(--tinta-suave);
  font-weight: 700;
}

.campo__ajuda {
  color: var(--tinta-suave);
  font-size: 14px;
  font-weight: 600;
}

.campo__ajuda:empty {
  display: none;
}

.campo__contador {
  justify-self: end;
  font-size: 12.5px;
}

.campo__erro {
  color: var(--alerta-tinta);
  font-size: 14px;
  font-weight: 700;
}

.campo__linha {
  color: var(--sucesso);
  font-size: 14.5px;
  font-weight: 700;
}

.campo--compacto label {
  font-size: 14px;
}

.opcional {
  color: var(--tinta-suave);
  font-weight: 500;
}

/* ---------- Sanfonas ---------- */
.sanfona {
  border: 1px solid var(--linha);
  border-radius: var(--raio);
  background: var(--superficie);
}

.sanfona h2 {
  font-size: inherit;
  letter-spacing: normal;
}

.sanfona__botao {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 56px;
  padding: 0 16px;
  border: 0;
  border-radius: var(--raio);
  background: none;
  font-size: 16px;
  font-weight: 800;
  text-align: left;
}

.sanfona__textos {
  display: grid;
  gap: 2px;
  padding: 10px 0;
}

.sanfona__resumo {
  color: var(--tinta-suave);
  font-size: 13.5px;
  font-weight: 600;
}

.sanfona__seta {
  margin-left: auto;
  flex: none;
  transition: transform 0.2s ease;
}

.sanfona__botao[aria-expanded='true'] .sanfona__seta {
  transform: rotate(180deg);
}

.sanfona__conteudo {
  display: grid;
  gap: 14px;
  padding: 4px 16px 16px;
}

.sanfona__vazio {
  color: var(--tinta-suave);
}

.sanfona__adicionar {
  justify-self: start;
}

.sanfona__adicionar.desativado {
  opacity: 0.5;
  pointer-events: none;
}

#campo-fotos:focus-visible + label {
  outline: 3px solid var(--laranja-forte);
  outline-offset: 3px;
}

.pendencias {
  display: grid;
  gap: 12px;
  margin: 0;
  padding: 0;
}

.pendencia {
  display: grid;
  gap: 8px;
  padding: 12px;
  list-style: none;
  border-radius: 10px;
  background: var(--papel);
}

.pendencia__titulo {
  font-weight: 800;
}

.pendencia__descricao {
  font-size: 14.5px;
  line-height: 1.45;
}

.pendencia__opcoes {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.pendencia__opcoes button {
  min-height: 44px;
  padding: 0 8px;
  border: 1.5px solid var(--linha-forte);
  border-radius: 10px;
  background: var(--superficie);
  font-size: 14px;
  font-weight: 700;
}

.pendencia__opcoes button[aria-pressed='true'] {
  border-color: var(--destaque-fundo);
  background: var(--destaque-fundo);
  color: var(--destaque-texto);
}

.pendencia__estado {
  color: var(--tinta-suave);
  font-size: 13.5px;
  font-weight: 600;
}

.nova {
  display: grid;
  gap: 10px;
  padding: 12px;
  border: 1.5px dashed var(--linha-forte);
  border-radius: 10px;
}

.nova .link {
  justify-self: start;
}

.fotos {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(96px, 1fr));
  gap: 10px;
  margin: 0;
  padding: 0;
}

.foto {
  display: grid;
  gap: 4px;
  list-style: none;
}

.foto__previa {
  padding: 0;
  border: 0;
  border-radius: 8px;
  overflow: hidden;
  background: var(--papel-2);
  aspect-ratio: 1;
}

.foto__previa img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.foto__remover {
  min-height: 40px;
  border: 0;
  background: none;
  color: var(--alerta-tinta);
  font-size: 13.5px;
  font-weight: 700;
  text-decoration: underline;
}

/* O botão de salvar fica sempre à mão, inclusive com o teclado aberto no celular. */
.formulario__salvar {
  position: sticky;
  bottom: 0;
  z-index: 5;
  display: grid;
  gap: 8px;
  margin: 0 calc(-1 * var(--margem));
  padding: 12px var(--margem) calc(12px + env(safe-area-inset-bottom));
  background: var(--veu-forte);
  border-top: 1px solid var(--linha);
  backdrop-filter: blur(6px);
}

.formulario__salvar .botao {
  width: 100%;
  min-height: 52px;
  font-size: 16px;
}

/* ---------- Confirmação ---------- */
.confirmacao {
  display: grid;
  gap: 14px;
  justify-items: start;
  padding: 28px 24px;
  border: 1px solid var(--linha);
  border-radius: var(--raio-g);
  background: var(--superficie);
}

.confirmacao:focus {
  outline: none;
}

.confirmacao__icone {
  display: grid;
  place-items: center;
  width: 52px;
  height: 52px;
  border-radius: 50%;
  background: var(--sucesso-fundo);
  color: var(--sucesso);
}

.confirmacao h1 {
  font-size: 28px;
}

.confirmacao__frase {
  font-size: 17px;
  line-height: 1.5;
}

.confirmacao__selo {
  color: var(--tinta-suave);
  font-size: 13px;
  font-weight: 600;
}

.confirmacao__acoes {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  width: 100%;
}

.confirmacao__acoes .botao {
  flex: 1 1 180px;
  min-height: 50px;
}

.ampliada {
  max-width: min(92vw, 900px);
  padding: 12px;
  border: 0;
  border-radius: var(--raio);
}

.ampliada::backdrop {
  background: rgba(20, 20, 22, 0.7);
}

.ampliada img {
  max-height: 75vh;
  margin: 0 auto 12px;
}

.ampliada form {
  display: flex;
  justify-content: flex-end;
}
</style>
