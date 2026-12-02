// Contratos da API Spring Boot (ver backend/.../ProjetoDtos.java e SimulacaoDtos.java).

export interface Camera {
  latitude: number
  longitude: number
  zoom: number
  pitch: number
  bearing: number
}

export interface Fonte {
  nome: string
  url: string
}

/** EXATA: o elemento mapeado é o próprio local. APROXIMADA: ponto representativo. MUNICIPAL: só o município. */
export type Precisao = 'EXATA' | 'APROXIMADA' | 'MUNICIPAL'

/** Local documentado de um projeto, com a fonte geográfica da posição. */
export interface LocalDoProjeto {
  id: number
  codigo: string
  nome: string
  descricao: string | null
  tipo: string
  precisao: Precisao
  municipio: string
  uf: string
  latitude: number
  longitude: number
  zoom: number
  principal: boolean
  fonte: Fonte
}

export type PapelDaFoto = 'PRINCIPAL' | 'ANTES' | 'DEPOIS'

export interface Foto {
  papel: PapelDaFoto
  /** Nulo quando a reutilização não está confirmada: a interface leva o visitante à fonte. */
  arquivo: string | null
  largura: number | null
  altura: number | null
  reutilizacaoConfirmada: boolean
  /** Só é verdadeiro quando a licença permite adaptação (ex.: CC BY); do contrário, o enquadramento original é mantido. */
  permiteRecorte: boolean
  baseReutilizacao: string | null
  textoAlternativo: string
  legenda: string
  credito: string
  dataRegistro: string | null
  fonte: Fonte
}

/** Indicadores da simulação (sempre dados de demonstração). */
export interface ResumoSimulacao {
  pendenciasAbertas: number
  primeiraPendenciaAberta: number | null
  ultimaVistoria: string | null
}

export interface ProjetoResumo {
  id: string
  nome: string
  municipio: string
  uf: string
  areaAtuacao: string
  latitude: number
  longitude: number
  /** Texto do marcador na visão geral (o município do local principal). */
  rotuloMapa: string
  camera: Camera
  miniatura: Foto | null
  locais: LocalDoProjeto[]
  simulacao: ResumoSimulacao
}

export interface ProjetoDetalhe {
  id: string
  nome: string
  municipio: string
  uf: string
  areaAtuacao: string
  contratante: string
  atuacaoQuanta: string
  destaque: { titulo: string; texto: string } | null
  latitude: number
  longitude: number
  rotuloMapa: string
  camera: Camera
  marco: { titulo: string; texto: string; data: string | null; dataRotulo: string }
  fonte: Fonte
  portfolioUrl: string
  fotos: Foto[]
  locais: LocalDoProjeto[]
}

// ---------- Simulação de vistoria (dados de demonstração) ----------

export interface LocalResumo {
  id: number
  nome: string
  precisao: Precisao
}

export interface Etapa {
  id: string
  nome: string
  local: LocalResumo | null
  avancoPrevisto: number
  avancoAtual: number
  diferencaPontos: number
  ultimaMedicao: string
}

export interface Pendencia {
  id: number
  titulo: string
  descricao: string | null
  local: LocalResumo | null
  situacao: 'ABERTA' | 'RESOLVIDA'
  /** Pendência do cenário de demonstração (fictícia). */
  exemplo: boolean
  abertaEm: string
  resolucao: string | null
}

export type AcaoSobrePendencia = 'ABERTA' | 'MANTIDA' | 'RESOLVIDA'

export interface MudancaDePendencia {
  pendenciaId: number
  titulo: string
  acao: AcaoSobrePendencia
  nota: string | null
}

export interface FotoDaVistoria {
  id: number
  nome: string
  url: string
}

export interface Vistoria {
  id: number
  dataVistoria: string
  registradaEm: string
  inicial: boolean
  local: LocalResumo | null
  etapaId: string
  etapaNome: string
  avancoAnterior: number
  avancoMedido: number
  avancoPrevisto: number
  evolucaoPontos: number
  diferencaPrevisto: number
  observacao: string | null
  pendencias: MudancaDePendencia[]
  fotos: FotoDaVistoria[]
}

export interface Acompanhamento {
  projetoId: string
  etapas: Etapa[]
  pendenciasAbertas: Pendencia[]
  historico: Vistoria[]
}

export type Decisao = 'MANTER' | 'RESOLVER'

export interface NovaVistoria {
  dataVistoria: string
  etapaId: string
  localId: number | null
  avancoMedido: number
  observacao: string
  pendencias: Array<{ pendenciaId: number; decisao: Decisao; nota: string }>
  novasPendencias: Array<{ titulo: string; descricao: string; localId: number | null }>
}

/** Corpo de erro da API (RFC 9457). */
export interface Problema {
  title?: string
  detail?: string
  campos?: Record<string, string>
}
