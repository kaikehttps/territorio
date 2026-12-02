import { reactive, watch } from 'vue'

export type Escopo = 'ce' | 'br'

/** Camada de fundo: automática (mapa físico de longe, satélite de perto), sempre satélite ou sempre mapa. */
export type Camada = 'auto' | 'satelite' | 'mapa'

export interface CameraSalva {
  centro: [number, number]
  zoom: number
  bearing: number
  pitch: number
}

interface EstadoDoMapa {
  escopo: Escopo
  selecionadoId: string | null
  /** Local documentado em exploração (estação, trecho, canteiro...). */
  localAtivoId: number | null
  painelAberto: boolean
  camada: Camada
  camera: CameraSalva | null
  /** Verdadeiro quando o próprio visitante escolheu um projeto (não é só o estado inicial). */
  escolhidoPeloVisitante: boolean
}

const CHAVE = 'territorio:mapa'

function estadoInicial(): EstadoDoMapa {
  const padrao: EstadoDoMapa = {
    escopo: 'ce',
    selecionadoId: 'linha-leste-metro',
    localAtivoId: null,
    painelAberto: false,
    camada: 'auto',
    camera: null,
    escolhidoPeloVisitante: false,
  }
  try {
    const salvo = sessionStorage.getItem(CHAVE)
    return salvo ? { ...padrao, ...(JSON.parse(salvo) as Partial<EstadoDoMapa>) } : padrao
  } catch {
    return padrao
  }
}

/**
 * Estado do mapa que sobrevive à navegação e ao recarregamento da aba: projeto e local selecionados,
 * painel, camada e enquadramento. Ao voltar da ficha, o mapa reabre exatamente como estava.
 */
export const mapaStore = reactive<EstadoDoMapa>(estadoInicial())

watch(mapaStore, (estado) => {
  try {
    sessionStorage.setItem(CHAVE, JSON.stringify(estado))
  } catch {
    // Sem armazenamento disponível: o estado continua valendo enquanto a página estiver aberta.
  }
})

/** Seleciona um projeto (e, opcionalmente, um local) por ação do visitante. */
export function escolherProjeto(projetoId: string, localId: number | null = null): void {
  if (mapaStore.selecionadoId !== projetoId) mapaStore.localAtivoId = null
  mapaStore.selecionadoId = projetoId
  if (localId !== null) mapaStore.localAtivoId = localId
  mapaStore.escolhidoPeloVisitante = true
}
