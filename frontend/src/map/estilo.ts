import type { Feature, FeatureCollection, MultiPolygon, Polygon, Position } from 'geojson'
import type { ExpressionSpecification, LayerSpecification, Map as MapaGl, StyleSpecification } from 'maplibre-gl'
import type { Camada, Escopo } from '../stores/mapaStore'

/**
 * Estilo cartográfico do Território. Nenhuma chave de API: todas as bases são abertas a consulta,
 * com atribuição exibida no próprio mapa.
 *
 *  - Visão geral (zoom baixo): mapa físico suave com sombreado de relevo, como na referência de arte.
 *  - Aproximação (zoom ≥ ~8,5): a imagem de satélite entra por fusão gradual, sobre relevo 3D.
 *  - Rótulos e divisas vêm de tiles vetoriais (OpenFreeMap / OpenStreetMap) e trocam de cor para
 *    continuarem legíveis sobre a imagem de satélite.
 */

const ESRI = 'https://server.arcgisonline.com/ArcGIS/rest/services'
const RELEVO = 'https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png'

/** Zoom em que a imagem de satélite começa e termina de aparecer. */
const SATELITE_INICIO = 8.2
const SATELITE_FIM = 9.8
/** No modo automático, a partir deste zoom o fundo exibido já é predominantemente o satélite. */
export const ZOOM_DO_SATELITE = (SATELITE_INICIO + SATELITE_FIM) / 2

/** Cidades que já têm marcador com rótulo próprio, para o rótulo genérico do mapa não duplicá-las. */
export const MUNICIPIOS_COM_MARCADOR = ['Fortaleza', 'João Pessoa', 'Manaus', 'Petrolina', 'Limoeiro do Norte']

/** Rótulos de cidade do OpenStreetMap: grandes aparecem de longe, pequenas só com a aproximação. */
const CAMADAS_DE_CIDADE = [
  { id: 'rotulo-cidade-grande', classes: ['city'], minzoom: 4, tamanho: [4, 10.5, 10, 14] },
  { id: 'rotulo-cidade-pequena', classes: ['town'], minzoom: 6.5, tamanho: [6.5, 11, 10, 14] },
]

function filtroDeCidades(classes: string[], nomesOcultos: string[]): ExpressionSpecification {
  return [
    'all',
    ['in', ['get', 'class'], ['literal', classes]],
    ['!', ['in', ['get', 'name'], ['literal', [...MUNICIPIOS_COM_MARCADOR, ...nomesOcultos]]]],
  ]
}

const nomeEmPortugues: ExpressionSpecification = ['coalesce', ['get', 'name:pt'], ['get', 'name']]

/** Cor que muda do tom escuro do mapa físico para o branco sobre satélite. */
const corDoTexto = (escuro: string, claro: string): ExpressionSpecification => [
  'interpolate', ['linear'], ['zoom'], SATELITE_INICIO + 0.4, escuro, SATELITE_FIM, claro,
]

/** Pares de cor [sobre o mapa físico, sobre o satélite]; a camada escolhida decide qual vale. */
const CORES = {
  oceano: ['#4f7ea3', '#d7ecff'],
  estado: ['#76705f', '#ffffff'],
  estadoHalo: ['rgba(248,246,240,0.85)', 'rgba(15,15,15,0.7)'],
  cidade: ['#33343a', '#ffffff'],
  cidadeHalo: ['rgba(250,248,243,0.92)', 'rgba(15,15,15,0.75)'],
  divisa: ['#8a846f', '#ffffff'],
  contornoUf: ['#38393d', '#ffe3c8'],
} as const satisfies Record<string, readonly [string, string]>

const PROPRIEDADES_DE_COR: Array<{ camada: string; propriedade: 'text-color' | 'text-halo-color' | 'line-color'; cor: keyof typeof CORES }> = [
  { camada: 'rotulo-oceano', propriedade: 'text-color', cor: 'oceano' },
  { camada: 'rotulo-estado', propriedade: 'text-color', cor: 'estado' },
  { camada: 'rotulo-estado', propriedade: 'text-halo-color', cor: 'estadoHalo' },
  { camada: 'rotulo-cidade-grande', propriedade: 'text-color', cor: 'cidade' },
  { camada: 'rotulo-cidade-grande', propriedade: 'text-halo-color', cor: 'cidadeHalo' },
  { camada: 'rotulo-cidade-pequena', propriedade: 'text-color', cor: 'cidade' },
  { camada: 'rotulo-cidade-pequena', propriedade: 'text-halo-color', cor: 'cidadeHalo' },
  { camada: 'divisas', propriedade: 'line-color', cor: 'divisa' },
  { camada: 'uf-contorno', propriedade: 'line-color', cor: 'contornoUf' },
]

const cor = (nome: keyof typeof CORES): ExpressionSpecification => corDoTexto(CORES[nome][0], CORES[nome][1])

type Limites = FeatureCollection<Polygon | MultiPolygon>

/** Polígono do mundo com o Ceará recortado: usado para esmaecer tudo que está fora do estado. */
export function construirMascara(ufs: Limites): Feature<Polygon> {
  const ceara = ufs.features.find((f) => f.properties?.uf === 'CE')
  const buracos: Position[][] = ceara
    ? ceara.geometry.type === 'Polygon'
      ? [ceara.geometry.coordinates[0]!]
      : ceara.geometry.coordinates.map((poligono) => poligono[0]!)
    : []
  const mundo: Position[] = [[-180, -85], [180, -85], [180, 85], [-180, 85], [-180, -85]]
  return { type: 'Feature', properties: {}, geometry: { type: 'Polygon', coordinates: [mundo, ...buracos] } }
}

export function construirEstilo(ufs: Limites): StyleSpecification {
  const camadasDeRotulo: LayerSpecification[] = [
    {
      id: 'rotulo-oceano',
      type: 'symbol',
      source: 'vetor',
      'source-layer': 'water_name',
      filter: ['==', ['get', 'class'], 'ocean'],
      layout: {
        'text-field': nomeEmPortugues,
        'text-font': ['Noto Sans Italic'],
        'text-size': ['interpolate', ['linear'], ['zoom'], 4, 11, 8, 15],
        'text-letter-spacing': 0.45,
        'text-transform': 'uppercase',
        'text-max-width': 6,
      },
      paint: { 'text-color': cor('oceano'), 'text-halo-color': 'rgba(255,255,255,0.35)', 'text-halo-width': 1 },
    },
    {
      id: 'rotulo-estado',
      type: 'symbol',
      source: 'vetor',
      'source-layer': 'place',
      minzoom: 4,
      maxzoom: 9.5,
      filter: ['==', ['get', 'class'], 'state'],
      layout: {
        'text-field': nomeEmPortugues,
        'text-font': ['Noto Sans Bold'],
        'text-size': ['interpolate', ['linear'], ['zoom'], 4, 11, 7, 16],
        'text-letter-spacing': 0.32,
        'text-transform': 'uppercase',
        'text-max-width': 7,
      },
      paint: {
        'text-color': cor('estado'),
        'text-halo-color': cor('estadoHalo'),
        'text-halo-width': 1.4,
      },
    },
    {
      id: 'rotulo-uf-projeto',
      type: 'symbol',
      source: 'ufs',
      minzoom: 3,
      maxzoom: 5,
      // O centro de "Amazonas" fica fora do quadro da visão do Brasil; o marcador de Manaus já o identifica.
      filter: ['!=', ['get', 'uf'], 'AM'],
      layout: {
        'text-field': ['get', 'nome'],
        'text-font': ['Noto Sans Bold'],
        'text-size': ['interpolate', ['linear'], ['zoom'], 3, 11, 5, 14],
        'text-letter-spacing': 0.28,
        'text-transform': 'uppercase',
      },
      paint: { 'text-color': '#8a4a12', 'text-halo-color': 'rgba(250,248,243,0.85)', 'text-halo-width': 1.4 },
    },
    // Cidades grandes dão contexto na visão do Brasil; as menores entram com a aproximação.
    ...CAMADAS_DE_CIDADE.map(
      ({ id, classes, minzoom, tamanho }): LayerSpecification => ({
        id,
        type: 'symbol',
        source: 'vetor',
        'source-layer': 'place',
        minzoom,
        filter: filtroDeCidades(classes, []),
        layout: {
          'text-field': nomeEmPortugues,
          'text-font': ['Noto Sans Regular'],
          'text-size': ['interpolate', ['linear'], ['zoom'], tamanho[0]!, tamanho[1]!, tamanho[2]!, tamanho[3]!],
          'text-anchor': 'bottom',
          'text-offset': [0, -0.35],
          'text-max-width': 7,
          'symbol-sort-key': ['coalesce', ['get', 'rank'], 99],
        },
        paint: {
          'text-color': cor('cidade'),
          'text-halo-color': cor('cidadeHalo'),
          'text-halo-width': 1.5,
        },
      }),
    ),
  ]

  return {
    version: 8,
    name: 'Território',
    glyphs: 'https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf',
    sources: {
      fisico: {
        type: 'raster',
        tiles: [`${ESRI}/World_Physical_Map/MapServer/tile/{z}/{y}/{x}`],
        tileSize: 256,
        maxzoom: 8,
        attribution: 'Mapa físico: Esri / US National Park Service',
      },
      satelite: {
        type: 'raster',
        tiles: [`${ESRI}/World_Imagery/MapServer/tile/{z}/{y}/{x}`],
        tileSize: 256,
        maxzoom: 18,
        attribution: 'Imagens: Esri, Vantor, Earthstar Geographics e comunidade GIS',
      },
      relevo: {
        type: 'raster-dem',
        tiles: [RELEVO],
        tileSize: 256,
        maxzoom: 15,
        encoding: 'terrarium',
        attribution: 'Relevo: Mapzen / AWS Terrain Tiles (SRTM, NASA)',
      },
      'relevo-sombreado': {
        type: 'raster-dem',
        tiles: [RELEVO],
        tileSize: 256,
        maxzoom: 15,
        encoding: 'terrarium',
      },
      vetor: {
        type: 'vector',
        url: 'https://tiles.openfreemap.org/planet',
        attribution:
          '<a href="https://openfreemap.org" target="_blank" rel="noopener">OpenFreeMap</a> © <a href="https://www.openmaptiles.org/" target="_blank" rel="noopener">OpenMapTiles</a> · dados © <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener">OpenStreetMap</a>',
      },
      ufs: {
        type: 'geojson',
        data: ufs,
        attribution: 'Limites estaduais: IBGE',
      },
      mascara: { type: 'geojson', data: construirMascara(ufs) },
    },
    terrain: { source: 'relevo', exaggeration: 1.3 },
    layers: [
      { id: 'fundo', type: 'background', paint: { 'background-color': '#e8e4d9' } },
      {
        id: 'mapa-fisico',
        type: 'raster',
        source: 'fisico',
        paint: { 'raster-saturation': -0.05, 'raster-contrast': 0.04, 'raster-fade-duration': 250 },
      },
      {
        id: 'sombreado',
        type: 'hillshade',
        source: 'relevo-sombreado',
        paint: {
          'hillshade-exaggeration': 0.32,
          'hillshade-shadow-color': '#4f4a3c',
          'hillshade-highlight-color': '#ffffff',
          'hillshade-accent-color': '#7d7762',
        },
      },
      {
        id: 'satelite',
        type: 'raster',
        source: 'satelite',
        paint: {
          'raster-opacity': ['interpolate', ['linear'], ['zoom'], SATELITE_INICIO, 0, SATELITE_FIM, 1],
          'raster-saturation': 0.08,
          'raster-fade-duration': 300,
        },
      },
      // Fora do Ceará, o mapa fica mais claro, como na referência (alterna com o escopo, ver aplicarEscopo).
      {
        id: 'mascara',
        type: 'fill',
        source: 'mascara',
        paint: { 'fill-color': '#f6f3ec', 'fill-opacity': 0.62, 'fill-opacity-transition': { duration: 900, delay: 0 } },
      },
      {
        id: 'uf-realce',
        type: 'fill',
        source: 'ufs',
        paint: { 'fill-color': '#e8710c', 'fill-opacity': 0, 'fill-opacity-transition': { duration: 900, delay: 0 } },
      },
      {
        id: 'divisas',
        type: 'line',
        source: 'vetor',
        'source-layer': 'boundary',
        minzoom: 3,
        filter: [
          'all',
          ['==', ['get', 'admin_level'], 4],
          ['!=', ['get', 'maritime'], 1],
          ['!=', ['get', 'disputed'], 1],
        ],
        paint: {
          'line-color': cor('divisa'),
          'line-opacity': 0.75,
          'line-width': ['interpolate', ['linear'], ['zoom'], 4, 0.6, 9, 1.1],
          'line-dasharray': [4, 2],
        },
      },
      {
        id: 'uf-contorno',
        type: 'line',
        source: 'ufs',
        paint: {
          'line-color': cor('contornoUf'),
          'line-width': ['interpolate', ['linear'], ['zoom'], 4, 1, 8, 1.8, 11, 2.4],
          'line-opacity': 0.92,
        },
        layout: { 'line-join': 'round' },
      },
      ...camadasDeRotulo,
    ],
  }
}

/**
 * Os locais do projeto selecionado têm marcador com rótulo próprio; seus nomes saem dos rótulos
 * genéricos de cidade para não aparecerem duas vezes.
 */
export function ocultarRotulosDeCidade(mapa: MapaGl, nomes: string[]): void {
  for (const { id, classes } of CAMADAS_DE_CIDADE) mapa.setFilter(id, filtroDeCidades(classes, nomes))
}

/**
 * Camada de fundo. "auto" é a transição original (mapa físico de longe, satélite de perto);
 * "satelite" e "mapa" fixam um dos dois em qualquer zoom, com rótulos na cor legível sobre cada fundo.
 */
export function aplicarCamada(mapa: MapaGl, camada: Camada): void {
  const opacidade: ExpressionSpecification | number =
    camada === 'auto' ? ['interpolate', ['linear'], ['zoom'], SATELITE_INICIO, 0, SATELITE_FIM, 1] : camada === 'satelite' ? 1 : 0
  mapa.setPaintProperty('satelite', 'raster-opacity', opacidade)
  for (const { camada: id, propriedade, cor: nome } of PROPRIEDADES_DE_COR) {
    const [escuro, claro] = CORES[nome]
    mapa.setPaintProperty(id, propriedade, camada === 'auto' ? corDoTexto(escuro, claro) : camada === 'satelite' ? claro : escuro)
  }
}

/**
 * Ceará: fora do estado fica esmaecido, como na referência.
 * Brasil: sem máscara, e os estados dos projetos recebem um leve realce laranja.
 */
export function aplicarEscopo(mapa: MapaGl, escopo: Escopo): void {
  const mascara: ExpressionSpecification = escopo === 'ce' ? ['interpolate', ['linear'], ['zoom'], 7, 0.62, 9, 0] : ['literal', 0]
  const realce: ExpressionSpecification =
    escopo === 'br' ? ['interpolate', ['linear'], ['zoom'], 4, 0.16, 8, 0.08, 9.5, 0] : ['literal', 0]
  mapa.setPaintProperty('mascara', 'fill-opacity', mascara)
  mapa.setPaintProperty('uf-realce', 'fill-opacity', realce)
}
