import { etiquetaDoIdioma } from '../i18n'

/** Converte "2026-07-22" em "22/07/2026" sem passar por fuso horário (a data é civil, não um instante). */
export function formatarData(iso: string | null | undefined): string {
  if (!iso) return ''
  const [ano, mes, dia] = iso.slice(0, 10).split('-')
  return `${dia}/${mes}/${ano}`
}

/** Data civil de hoje no formato do input type="date" (AAAA-MM-DD), no fuso do navegador. */
export function hojeIso(agora: Date = new Date()): string {
  const mes = String(agora.getMonth() + 1).padStart(2, '0')
  const dia = String(agora.getDate()).padStart(2, '0')
  return `${agora.getFullYear()}-${mes}-${dia}`
}

export function formatarDataHora(iso: string): string {
  return new Intl.DateTimeFormat(etiquetaDoIdioma(), { dateStyle: 'short', timeStyle: 'short', timeZone: 'America/Fortaleza' }).format(new Date(iso))
}
