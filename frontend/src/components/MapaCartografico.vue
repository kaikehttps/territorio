<script setup lang="ts">
import { AttributionControl, Map as MapaGl, Marker, NavigationControl, ScaleControl, type PaddingOptions } from 'maplibre-gl'
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { SELO_SIMULACAO } from '../api/cliente'
import type { LocalDoProjeto, ProjetoResumo } from '../api/tipos'
import { distanciaEmKm, duracaoDoVoo, enquadramentoDoEscopo, limitesDosPontos, suavizar } from '../map/camera'
import { consultarDataDaImagem, type DataDaImagem } from '../map/dataDaImagem'
import { aplicarCamada, aplicarEscopo, construirEstilo, ocultarRotulosDeCidade, ZOOM_DO_SATELITE } from '../map/estilo'
import '../map/worker'
import { escolherProjeto, mapaStore, type Escopo } from '../stores/mapaStore'
import FichaDoLocal from './FichaDoLocal.vue'

const props = withDefaults(
  defineProps<{
    projetos: ProjetoResumo[]
    escopo: Escopo
    /** Altura (px) coberta por elementos de fora do mapa na parte de baixo, como a lista no celular. */
    obstrucaoInferior?: number
  }>(),
  { obstrucaoInferior: 0 },
)

const recipiente = ref<HTMLDivElement | null>(null)
const caixaDaFicha = ref<HTMLDivElement | null>(null)
const ficha = ref<InstanceType<typeof FichaDoLocal> | null>(null)
const carregando = ref(true)
const falhou = ref(false)
const zoomAtual = ref(0)
const pitchAtual = ref(0)
const dataDaImagem = ref<DataDaImagem | null | 'carregando'>(null)

let mapa: MapaGl | null = null
let estiloPronto = false
const marcadoresDeProjeto = new Map<string, { marcador: Marker; elemento: HTMLButtonElement }>()
const marcadoresDeLocal = new Map<number, { marcador: Marker; elemento: HTMLButtonElement }>()

const projetoSelecionado = computed(() => props.projetos.find((p) => p.id === mapaStore.selecionadoId) ?? null)
/** Local escolhido pelo visitante. Projetos com vários locais começam sem local: o visitante escolhe no mapa ou na lista. */
const localAtivo = computed<LocalDoProjeto | null>(() => projetoSelecionado.value?.locais.find((l) => l.id === mapaStore.localAtivoId) ?? null)
const fichaVisivel = computed(() => mapaStore.painelAberto && !!projetoSelecionado.value && !!localAtivo.value)
const inclinado = computed(() => pitchAtual.value > 10)
/** Fundo realmente exibido: no modo automático, o satélite entra ao se aproximar do chão. */
const camadaEfetiva = computed<'mapa' | 'satelite'>(() =>
  mapaStore.camada === 'auto' ? (zoomAtual.value >= ZOOM_DO_SATELITE ? 'satelite' : 'mapa') : mapaStore.camada,
)
const rotuloReenquadrar = computed(() => (props.escopo === 'ce' ? 'Visão geral do Ceará' : 'Visão geral do Brasil'))

const traducoes: Record<string, string> = {
  'NavigationControl.ZoomIn': 'Aproximar',
  'NavigationControl.ZoomOut': 'Afastar',
  'NavigationControl.ResetBearing': 'Apontar o mapa para o norte',
  'AttributionControl.ToggleAttribution': 'Mostrar ou ocultar créditos do mapa',
  'AttributionControl.MapFeedback': 'Enviar comentário sobre o mapa',
  'LogoControl.Title': 'Logotipo do MapLibre',
  'Map.Title': 'Mapa',
  'Marker.Title': 'Marcador',
  'Popup.Close': 'Fechar',
}

/**
 * Zoom a partir do qual o projeto selecionado aparece pelos seus locais. Locais próximos entre si
 * (estações de uma linha) só se separam perto do chão; locais espalhados (cidades-polo, estruturas de um canal)
 * aparecem logo, para o visitante escolher.
 */
function zoomDosLocais(projeto: ProjetoResumo): number {
  const pontos = projeto.locais.map((l) => [l.longitude, l.latitude] as [number, number])
  let maior = 0
  for (const a of pontos) for (const b of pontos) maior = Math.max(maior, distanciaEmKm(a, b))
  return maior > 30 ? 6 : 10.5
}

// ------------------------------------------------------------------ marcadores

/**
 * Botão do marcador. Ponto e rótulo ficam dentro do mesmo botão, então os dois respondem ao primeiro toque.
 * O pointerdown não chega ao mapa: assim o clique num marcador nunca vira o início de um arraste.
 */
function criarBotao(classe: string, rotulo: string, aoAcionar: () => void): HTMLButtonElement {
  const elemento = document.createElement('button')
  elemento.type = 'button'
  elemento.className = classe
  elemento.innerHTML = '<span class="terr-marcador__ponto"></span><span class="terr-marcador__rotulo"></span><span class="terr-marcador__selo" hidden></span>'
  elemento.querySelector('.terr-marcador__rotulo')!.textContent = rotulo
  for (const evento of ['pointerdown', 'mousedown', 'touchstart', 'dblclick'] as const) {
    elemento.addEventListener(evento, (e) => e.stopPropagation())
  }
  elemento.addEventListener('click', (e) => {
    e.stopPropagation()
    aoAcionar()
  })
  return elemento
}

function atualizarSelo(elemento: HTMLButtonElement, pendencias: number): void {
  const selo = elemento.querySelector<HTMLElement>('.terr-marcador__selo')!
  selo.hidden = pendencias === 0
  selo.textContent = String(pendencias)
  selo.title = `${pendencias} ${pendencias === 1 ? 'pendência' : 'pendências'} · ${SELO_SIMULACAO}`
}

function criarMarcadoresDeProjeto(): void {
  if (!mapa) return
  for (const projeto of props.projetos) {
    const elemento = criarBotao('terr-marcador', projeto.rotuloMapa, () => selecionarProjeto(projeto.id))
    const marcador = new Marker({ element: elemento, anchor: 'center' }).setLngLat([projeto.longitude, projeto.latitude]).addTo(mapa)
    marcadoresDeProjeto.set(projeto.id, { marcador, elemento })
  }
}

/** Os locais do projeto selecionado ganham marcadores próprios, recriados a cada troca de projeto. */
function recriarMarcadoresDeLocal(): void {
  marcadoresDeLocal.forEach(({ marcador }) => marcador.remove())
  marcadoresDeLocal.clear()
  const projeto = projetoSelecionado.value
  if (!mapa || !projeto) return
  for (const local of projeto.locais) {
    const rotulo = local.precisao === 'APROXIMADA' ? `${local.nome} (aprox.)` : local.nome
    const elemento = criarBotao('terr-marcador terr-marcador--local', rotulo, () => selecionarLocal(local.id))
    const marcador = new Marker({ element: elemento, anchor: 'center' }).setLngLat([local.longitude, local.latitude]).addTo(mapa)
    marcadoresDeLocal.set(local.id, { marcador, elemento })
  }
  if (estiloPronto) ocultarRotulosDeCidade(mapa, projeto.locais.map((l) => l.nome))
}

/** Seleção, visibilidade e indicadores de todos os marcadores conforme o estado atual. */
function atualizarMarcadores(): void {
  const projeto = projetoSelecionado.value
  const mostrarLocais = !!projeto && projeto.locais.length > 0 && zoomAtual.value >= zoomDosLocais(projeto)
  for (const p of props.projetos) {
    const item = marcadoresDeProjeto.get(p.id)
    if (!item) continue
    const selecionado = p.id === mapaStore.selecionadoId
    item.elemento.classList.toggle('terr-marcador--selecionado', selecionado)
    item.elemento.setAttribute('aria-pressed', String(selecionado))
    item.elemento.setAttribute('aria-label', `${p.nome}, ${p.rotuloMapa} (${p.uf})`)
    // Perto do chão, o projeto selecionado é representado pelos seus locais.
    item.elemento.hidden = (props.escopo === 'ce' && p.uf !== 'CE') || (selecionado && mostrarLocais)
    item.marcador.getElement().style.zIndex = selecionado ? '4' : '2'
    atualizarSelo(item.elemento, p.simulacao.pendenciasAbertas)
  }
  for (const local of projeto?.locais ?? []) {
    const item = marcadoresDeLocal.get(local.id)
    if (!item) continue
    const ativo = local.id === localAtivo.value?.id
    item.elemento.classList.toggle('terr-marcador--selecionado', ativo)
    item.elemento.setAttribute('aria-pressed', String(ativo))
    item.elemento.setAttribute('aria-label', `${local.nome}, ${local.municipio} (${local.uf})`)
    item.elemento.hidden = !mostrarLocais
    item.marcador.getElement().style.zIndex = ativo ? '6' : '3'
  }
}

// ------------------------------------------------------------------ câmera

/** Quanto da parte de baixo do mapa está coberto (ficha aberta ou lista do celular). */
function coberturaInferior(): number {
  const caixa = caixaDaFicha.value
  const tela = recipiente.value
  if (fichaVisivel.value && caixa && tela) {
    const rFicha = caixa.getBoundingClientRect()
    const rTela = tela.getBoundingClientRect()
    // No computador a ficha fica num canto: só conta se ela passar pelo meio do mapa.
    const cobreOMeio = rFicha.right > rTela.left + rTela.width / 2 - 60
    if (cobreOMeio) return Math.max(0, rTela.bottom - rFicha.top)
  }
  return props.obstrucaoInferior
}

/** O local aparece na área livre do mapa (dentro da tela, acima da ficha) e perto do chão? */
function pontoAVista(local: LocalDoProjeto): boolean {
  if (!mapa || !recipiente.value || mapa.getZoom() < local.zoom - 2) return false
  const { x, y } = mapa.project([local.longitude, local.latitude])
  const { clientWidth: largura, clientHeight: altura } = recipiente.value
  return x > 24 && x < largura - 24 && y > 60 && y < altura - coberturaInferior() - 24
}

/** O ponto fica no meio da área livre, acima da ficha, para nunca ser coberto por ela. */
function deslocamento(): [number, number] {
  const tela = recipiente.value
  if (!tela) return [0, 0]
  const largura = tela.clientWidth
  // No computador a ficha fica no canto esquerdo: a área livre é a faixa à direita dela.
  let esquerdaLivre = 0
  const caixa = caixaDaFicha.value
  if (fichaVisivel.value && caixa) {
    const rFicha = caixa.getBoundingClientRect()
    const rTela = tela.getBoundingClientRect()
    const cobreOMeio = rFicha.right > rTela.left + rTela.width / 2 - 60
    if (!cobreOMeio) esquerdaLivre = rFicha.right - rTela.left
  }
  // O rótulo fica à direita do ponto: o conjunto ponto + nome é que fica centralizado, para o nome caber inteiro.
  const rotulo = localAtivo.value ? marcadoresDeLocal.get(localAtivo.value.id)?.elemento.querySelector<HTMLElement>('.terr-marcador__rotulo') : null
  const meioDoRotulo = rotulo ? (rotulo.offsetWidth + 14) / 2 : 0
  const centroLivre = esquerdaLivre + (largura - esquerdaLivre) / 2
  const xDoPonto = Math.max(esquerdaLivre + 40, centroLivre - meioDoRotulo)
  return [Math.round(xDoPonto - largura / 2), -Math.round(coberturaInferior() / 2)]
}

function voarParaLocal(local: LocalDoProjeto, projeto: ProjetoResumo): void {
  if (!mapa) return
  const centro = mapa.getCenter()
  const km = distanciaEmKm([centro.lng, centro.lat], [local.longitude, local.latitude])
  // Um novo flyTo interrompe o voo anterior: a câmera segue sempre a seleção mais recente.
  mapa.flyTo({
    center: [local.longitude, local.latitude],
    zoom: local.zoom,
    pitch: local.precisao === 'MUNICIPAL' ? 30 : projeto.camera.pitch,
    bearing: projeto.camera.bearing,
    offset: deslocamento(),
    duration: km < 30 ? 1800 : duracaoDoVoo(km),
    curve: 1.6,
    easing: suavizar,
    essential: false,
  })
}

/** Mostra todos os locais do projeto para o visitante escolher. */
function enquadrarLocais(projeto: ProjetoResumo): void {
  if (!mapa || !recipiente.value) return
  const { clientWidth: largura, clientHeight: altura } = recipiente.value
  const baixo = coberturaInferior() + 48
  // Os rótulos se estendem para a direita do ponto: mais folga desse lado.
  const padding: PaddingOptions = { top: 72, left: 48, right: Math.min(250, largura * 0.58), bottom: Math.min(baixo, altura - 160) }
  mapa.fitBounds(limitesDosPontos(projeto.locais.map((l) => [l.longitude, l.latitude])), {
    padding,
    maxZoom: 14,
    pitch: 0,
    bearing: 0,
    duration: 2600,
    easing: suavizar,
    essential: false,
  })
}

async function focarFicha(): Promise<void> {
  await nextTick()
  ficha.value?.focar()
}

/** Cartão, rótulo e marcador do projeto chegam aqui. Um só local: vai direto. Vários: mostra os pontos para escolher. */
function selecionarProjeto(id: string): void {
  const projeto = props.projetos.find((p) => p.id === id)
  if (!projeto) return
  escolherProjeto(id)
  if (projeto.locais.length === 1) {
    selecionarLocal(projeto.locais[0]!.id)
    return
  }
  mapaStore.localAtivoId = null
  mapaStore.painelAberto = false
  if (projeto.locais.length > 1) enquadrarLocais(projeto)
}

/** Item da lista, rótulo ou marcador do local: aproxima, destaca o ponto e abre a ficha compacta. */
function selecionarLocal(localId: number, projetoId: string | null = mapaStore.selecionadoId): void {
  const projeto = props.projetos.find((p) => p.id === projetoId)
  const local = projeto?.locais.find((l) => l.id === localId)
  if (!projeto || !local) return
  escolherProjeto(projeto.id, localId)
  mapaStore.painelAberto = true
  // A ficha precisa existir para medir a altura antes de calcular onde o ponto deve parar.
  void nextTick(() => {
    voarParaLocal(local, projeto)
    void focarFicha()
  })
}

/** Detalhes abertos ou fechados: reposiciona o ponto acima da ficha, sem novo voo. */
function reposicionar(): void {
  const local = localAtivo.value
  if (!mapa || !local) return
  mapa.easeTo({ center: [local.longitude, local.latitude], offset: deslocamento(), duration: 450, essential: false })
}

function fecharFicha(): void {
  mapaStore.painelAberto = false
}

function enquadrarEscopo(): void {
  if (!mapa) return
  mapaStore.painelAberto = false
  const { bounds, padding } = enquadramentoDoEscopo(props.escopo, props.projetos.map((p) => [p.longitude, p.latitude]))
  const ajustado = { ...padding, bottom: (padding.bottom ?? 0) + props.obstrucaoInferior }
  mapa.fitBounds(bounds, { padding: ajustado, pitch: 0, bearing: 0, duration: props.escopo === 'br' ? 5200 : 4000, curve: 1.8, easing: suavizar, essential: false })
}

/** Inclinar mostra o relevo do terreno, sem perder o ponto selecionado. */
function alternarInclinacao(): void {
  const local = localAtivo.value
  if (!mapa) return
  mapa.easeTo({
    pitch: inclinado.value ? 0 : 60,
    ...(local ? { center: [local.longitude, local.latitude] as [number, number], offset: deslocamento() } : {}),
    duration: 900,
    essential: false,
  })
}

function escolherCamada(camada: 'mapa' | 'satelite'): void {
  mapaStore.camada = camada
}

function salvarCamera(): void {
  if (!mapa) return
  const centro = mapa.getCenter()
  mapaStore.camera = { centro: [centro.lng, centro.lat], zoom: mapa.getZoom(), bearing: mapa.getBearing(), pitch: mapa.getPitch() }
}

// ------------------------------------------------------------------ ciclo de vida

onMounted(async () => {
  if (!recipiente.value) return
  try {
    const resposta = await fetch('/data/ufs.geojson')
    if (!resposta.ok) throw new Error(`Limites estaduais indisponíveis (${resposta.status})`)
    const ufs = await resposta.json()
    if (!recipiente.value) return

    const salva = mapaStore.camera
    const { bounds, padding } = enquadramentoDoEscopo(props.escopo, props.projetos.map((p) => [p.longitude, p.latitude]))

    mapa = new MapaGl({
      container: recipiente.value,
      style: construirEstilo(ufs),
      attributionControl: false,
      locale: traducoes,
      minZoom: 3.2,
      maxZoom: 18,
      maxPitch: 72,
      renderWorldCopies: false,
      // Voltando de outra tela, retoma exatamente o enquadramento anterior; senão, enquadra o escopo.
      ...(salva ? { center: salva.centro, zoom: salva.zoom, bearing: salva.bearing, pitch: salva.pitch } : { bounds, fitBoundsOptions: { padding } }),
    })

    mapa.addControl(new NavigationControl({ visualizePitch: true }), 'top-right')
    mapa.addControl(new ScaleControl({ unit: 'metric' }), 'bottom-left')
    mapa.addControl(new AttributionControl({ compact: true }), 'bottom-right')

    mapa.on('load', () => {
      if (!mapa) return
      const creditos = recipiente.value?.querySelector('.maplibregl-ctrl-attrib')
      creditos?.classList.remove('maplibregl-compact-show')
      creditos?.removeAttribute('open')
      aplicarEscopo(mapa, props.escopo)
      aplicarCamada(mapa, mapaStore.camada)
      estiloPronto = true
      zoomAtual.value = mapa.getZoom()
      pitchAtual.value = mapa.getPitch()
      criarMarcadoresDeProjeto()
      recriarMarcadoresDeLocal()
      atualizarMarcadores()
      carregando.value = false
      // Chegou com um local escolhido (ex.: "Voltar ao mapa" depois da vistoria) mas a câmera está longe dele.
      const local = localAtivo.value
      const projeto = projetoSelecionado.value
      if (fichaVisivel.value && local && projeto) {
        void nextTick(() => {
          if (!pontoAVista(local)) voarParaLocal(local, projeto)
        })
      }
    })
    mapa.on('zoom', () => {
      if (!mapa) return
      zoomAtual.value = mapa.getZoom()
    })
    mapa.on('zoomend', atualizarMarcadores)
    mapa.on('pitchend', () => {
      if (mapa) pitchAtual.value = mapa.getPitch()
    })
    mapa.on('moveend', () => {
      if (!mapa) return
      pitchAtual.value = mapa.getPitch()
      salvarCamera()
    })
  } catch (erro) {
    console.error('Falha ao iniciar o mapa', erro)
    falhou.value = true
    carregando.value = false
  }
})

onBeforeUnmount(() => {
  estiloPronto = false
  marcadoresDeProjeto.clear()
  marcadoresDeLocal.clear()
  mapa?.remove()
  mapa = null
})

watch(() => mapaStore.selecionadoId, () => {
  recriarMarcadoresDeLocal()
  atualizarMarcadores()
})
watch(() => [mapaStore.localAtivoId, props.escopo, props.projetos], atualizarMarcadores, { deep: false })
// Mostra ou esconde os locais assim que o zoom cruza o limiar (não só ao fim do movimento).
watch(
  () => (projetoSelecionado.value ? zoomAtual.value >= zoomDosLocais(projetoSelecionado.value) : false),
  atualizarMarcadores,
)
watch(() => props.escopo, (escopo) => {
  if (mapa && estiloPronto) aplicarEscopo(mapa, escopo)
})
watch(() => mapaStore.camada, (camada) => {
  if (mapa && estiloPronto) aplicarCamada(mapa, camada)
})

// A data da imagem é consultada para o ponto exibido na ficha.
watch(
  () => (fichaVisivel.value && localAtivo.value ? `${localAtivo.value.latitude},${localAtivo.value.longitude}` : null),
  async (chave) => {
    if (!chave || !localAtivo.value) return
    dataDaImagem.value = 'carregando'
    const resultado = await consultarDataDaImagem(localAtivo.value.latitude, localAtivo.value.longitude)
    if (chave === `${localAtivo.value?.latitude},${localAtivo.value?.longitude}`) dataDaImagem.value = resultado
  },
  { immediate: true },
)

defineExpose({ selecionarProjeto, selecionarLocal, enquadrarEscopo })
</script>

<template>
  <div class="mapa" :class="{ 'mapa--com-ficha': fichaVisivel }">
    <div ref="recipiente" class="mapa__tela" role="region" aria-label="Mapa dos projetos"></div>

    <div class="mapa__camadas" role="group" aria-label="Fundo do mapa">
      <button type="button" :aria-pressed="camadaEfetiva === 'mapa'" @click="escolherCamada('mapa')">Mapa</button>
      <button type="button" :aria-pressed="camadaEfetiva === 'satelite'" @click="escolherCamada('satelite')">Satélite</button>
    </div>

    <button type="button" class="mapa__reenquadrar" :title="rotuloReenquadrar" :aria-label="rotuloReenquadrar" @click="enquadrarEscopo">
      <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M4 9V5h4M20 9V5h-4M4 15v4h4M20 15v4h-4" />
        <circle cx="12" cy="12" r="2.2" />
      </svg>
    </button>

    <div v-if="fichaVisivel && projetoSelecionado && localAtivo" ref="caixaDaFicha" class="mapa__ficha">
      <FichaDoLocal
        ref="ficha"
        :projeto="projetoSelecionado"
        :local="localAtivo"
        :data-da-imagem="dataDaImagem"
        :satelite="camadaEfetiva === 'satelite'"
        :inclinado="inclinado"
        :pode-inclinar="true"
        @fechar="fecharFicha"
        @inclinar="alternarInclinacao"
        @redimensionar="reposicionar"
      />
    </div>

    <div v-if="carregando" class="mapa__aviso" role="status">Carregando o mapa…</div>
    <div v-else-if="falhou" class="mapa__aviso mapa__aviso--erro" role="alert">
      Não foi possível carregar o mapa. Verifique a conexão e recarregue a página.
    </div>
  </div>
</template>

<style scoped>
.mapa {
  position: relative;
  height: 100%;
  min-height: 320px;
  border-radius: var(--raio);
  overflow: hidden;
  border: 1px solid var(--linha);
  background: #e8e4d9;
  box-shadow: var(--sombra);
}

.mapa__tela {
  position: absolute;
  inset: 0;
}

.mapa__camadas {
  position: absolute;
  left: 12px;
  top: 12px;
  display: inline-flex;
  padding: 3px;
  border-radius: 999px;
  background: rgba(35, 36, 38, 0.88);
  backdrop-filter: blur(6px);
}

.mapa__camadas button {
  min-height: 38px;
  padding: 0 16px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  color: rgba(255, 255, 255, 0.9);
  font-size: 13.5px;
  font-weight: 700;
}

.mapa__camadas button[aria-pressed='true'] {
  background: var(--branco);
  color: var(--tinta);
}

.mapa__camadas button:focus-visible {
  outline-color: #ffb27a;
  outline-offset: 1px;
}

.mapa__reenquadrar {
  position: absolute;
  top: 118px;
  right: 10px;
  display: grid;
  place-items: center;
  width: 29px;
  height: 29px;
  padding: 0;
  border: 0;
  border-radius: 4px;
  background: var(--branco);
  color: var(--tinta);
  box-shadow: 0 0 0 2px rgba(0, 0, 0, 0.1);
}

.mapa__reenquadrar:hover {
  background: #f2f2f2;
  color: var(--laranja-tinta);
}

/* Ficha compacta sobre o mapa: canto inferior esquerdo no computador, faixa inferior no celular. */
.mapa__ficha {
  position: absolute;
  left: 12px;
  bottom: 12px;
  z-index: 3;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  width: min(380px, calc(100% - 24px));
  max-height: calc(100% - 70px);
}

.mapa__aviso {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgba(248, 246, 242, 0.88);
  color: var(--tinta-suave);
  font-weight: 600;
  text-align: center;
}

.mapa__aviso--erro {
  color: var(--laranja-tinta);
}

@media (max-width: 899px) {
  .mapa {
    border-radius: 0;
    border: 0;
    box-shadow: none;
  }

  .mapa__ficha {
    left: 8px;
    right: 8px;
    bottom: 8px;
    width: auto;
    max-height: calc(100% - 64px);
  }

  .mapa__reenquadrar {
    width: 36px;
    height: 36px;
    top: 132px;
  }

  /* Créditos e escala acima da lista recolhida. */
  .mapa :deep(.maplibregl-ctrl-bottom-left),
  .mapa :deep(.maplibregl-ctrl-bottom-right) {
    bottom: var(--folga-dos-controles, 0px);
  }
}
</style>

<style>
/* O botão tem 44 px de área de clique e a âncora central coincide com a coordenada real; o rótulo
   fica solto ao lado, dentro do mesmo botão, e também responde ao clique.
   Atenção: NÃO definir "position" aqui. O MapLibre já aplica "position: absolute" (classe maplibregl-marker)
   e sobrescrevê-lo faz os marcadores empilharem no fluxo, deslocando cada um 26 px a mais que o anterior. */
.terr-marcador {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  padding: 0;
  border: 0;
  background: none;
  cursor: pointer;
  font-family: inherit;
}

.terr-marcador[hidden] {
  display: none;
}

.terr-marcador__ponto {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: #232426;
  border: 3px solid #ffffff;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.45);
  transition: transform 0.2s ease, background-color 0.2s ease;
}

.terr-marcador__rotulo {
  position: absolute;
  left: calc(50% + 14px);
  top: 50%;
  transform: translateY(-50%);
  padding: 4px 10px;
  border-radius: 6px;
  background: #ffffff;
  color: #232426;
  font-size: 13px;
  font-weight: 700;
  line-height: 1.2;
  white-space: nowrap;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.3);
  transition: background-color 0.2s ease, color 0.2s ease;
}

.terr-marcador__selo {
  position: absolute;
  left: calc(50% + 2px);
  top: 2px;
  display: grid;
  place-items: center;
  min-width: 18px;
  height: 18px;
  padding: 0 4px;
  border: 2px solid #ffffff;
  border-radius: 999px;
  background: #b3261e;
  color: #ffffff;
  font-size: 10.5px;
  font-weight: 800;
  line-height: 1;
}

.terr-marcador__selo[hidden] {
  display: none;
}

.terr-marcador:hover .terr-marcador__ponto {
  transform: scale(1.2);
}

.terr-marcador:hover .terr-marcador__rotulo {
  box-shadow: 0 0 0 2px #e8710c, 0 1px 6px rgba(0, 0, 0, 0.3);
}

.terr-marcador:focus-visible {
  outline: 3px solid #bf5507;
  outline-offset: -4px;
  border-radius: 50%;
}

.terr-marcador--local .terr-marcador__ponto {
  width: 14px;
  height: 14px;
  background: #ffffff;
  border: 3px solid #e8710c;
}

.terr-marcador--local .terr-marcador__rotulo {
  font-size: 12.5px;
}

.terr-marcador--selecionado .terr-marcador__ponto {
  width: 22px;
  height: 22px;
  background: #e8710c;
  border: 3px solid #ffffff;
  animation: terr-pulso 2.2s ease-out infinite;
}

.terr-marcador--selecionado .terr-marcador__rotulo {
  background: #bf5507;
  color: #ffffff;
  font-size: 13.5px;
}

@keyframes terr-pulso {
  0% {
    box-shadow: 0 1px 6px rgba(0, 0, 0, 0.45), 0 0 0 0 rgba(232, 113, 12, 0.55);
  }
  100% {
    box-shadow: 0 1px 6px rgba(0, 0, 0, 0.45), 0 0 0 20px rgba(232, 113, 12, 0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .terr-marcador--selecionado .terr-marcador__ponto {
    animation: none;
  }
}
</style>
