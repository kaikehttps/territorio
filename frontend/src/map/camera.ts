import type { LngLatBoundsLike, PaddingOptions } from 'maplibre-gl'
import type { Camera } from '../api/tipos'
import type { Escopo } from '../stores/mapaStore'

/** Limites do Ceará (com folga para o litoral e a divisa com o Piauí). */
export const LIMITES_CEARA: LngLatBoundsLike = [
  [-41.55, -7.95],
  [-37.0, -2.65],
]

export const PADDING_CEARA: PaddingOptions = { top: 36, bottom: 36, left: 36, right: 36 }
// A folga à direita é maior porque o rótulo de cada marcador se estende para esse lado.
export const PADDING_BRASIL: PaddingOptions = { top: 110, bottom: 100, left: 80, right: 170 }

export interface Enquadramento {
  bounds: LngLatBoundsLike
  padding: PaddingOptions
}

/** Limites que contêm todos os pontos dados (longitude, latitude). */
export function limitesDosPontos(pontos: Array<[number, number]>): LngLatBoundsLike {
  const lngs = pontos.map((p) => p[0])
  const lats = pontos.map((p) => p[1])
  return [
    [Math.min(...lngs), Math.min(...lats)],
    [Math.max(...lngs), Math.max(...lats)],
  ]
}

export function enquadramentoDoEscopo(escopo: Escopo, pontosDoBrasil: Array<[number, number]>): Enquadramento {
  return escopo === 'ce'
    ? { bounds: LIMITES_CEARA, padding: PADDING_CEARA }
    : { bounds: limitesDosPontos(pontosDoBrasil), padding: PADDING_BRASIL }
}

/** Distância em km entre dois pontos (fórmula de Haversine). */
export function distanciaEmKm(a: [number, number], b: [number, number]): number {
  const rad = (g: number) => (g * Math.PI) / 180
  const dLat = rad(b[1] - a[1])
  const dLng = rad(b[0] - a[0])
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(rad(a[1])) * Math.cos(rad(b[1])) * Math.sin(dLng / 2) ** 2
  return 2 * 6371 * Math.asin(Math.sqrt(h))
}

/**
 * Duração do voo: curtos saltos são ágeis; atravessar o país (Fortaleza → Manaus, ~2.800 km)
 * ganha o tempo de uma chegada cinematográfica, mas nunca passa de 7,5 s.
 */
export function duracaoDoVoo(kmPercorridos: number): number {
  return Math.round(Math.min(7500, Math.max(3200, 2600 + kmPercorridos * 1.6)))
}

/** Curva suave de entrada e saída, para o voo acelerar e frear sem solavancos. */
export const suavizar = (t: number): number => (t < 0.5 ? 4 * t * t * t : 1 - (-2 * t + 2) ** 3 / 2)

export function cameraDoProjeto(camera: Camera) {
  return {
    center: [camera.longitude, camera.latitude] as [number, number],
    zoom: camera.zoom,
    pitch: camera.pitch,
    bearing: camera.bearing,
  }
}
