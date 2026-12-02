import type { Precisao } from '../api/tipos'
import { t } from '../i18n'

/**
 * Coordenadas em graus decimais com ponto (formato aceito por qualquer mapa ou GPS), sempre na ordem
 * latitude, longitude. Cinco casas decimais ≈ 1 metro.
 */
export function formatarCoordenada(valor: number): string {
  return valor.toFixed(5)
}

/** Texto copiado pelo botão "Copiar coordenadas": exatamente o que o painel exibe. */
export function textoDasCoordenadas(latitude: number, longitude: number): string {
  return `${formatarCoordenada(latitude)}, ${formatarCoordenada(longitude)}`
}

/** Link oficial do Google Maps que abre um pino nas mesmas coordenadas exibidas e copiadas. */
export function urlGoogleMaps(latitude: number, longitude: number): string {
  return `https://www.google.com/maps/search/?api=1&query=${formatarCoordenada(latitude)}%2C${formatarCoordenada(longitude)}`
}

/** Nome do nível de precisão no idioma atual: "Local identificado", "Localização aproximada"... */
export function rotuloPrecisao(precisao: Precisao): string {
  return t().precisao[precisao]
}
