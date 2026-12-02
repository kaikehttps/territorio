import type { Vistoria } from '../api/tipos'
import { t } from '../i18n'

/**
 * Regras e textos da vistoria. A API recalcula tudo ao salvar; estas funções existem para o formulário
 * reagir a cada tecla e para escrever "o que mudou" a partir do que foi gravado, no idioma atual.
 */

/** "8 pontos percentuais" ou "1 ponto percentual" (no idioma atual). */
export function pontos(n: number): string {
  return t().comum.pontos(n)
}

/** Relação com o previsto: "10 pontos percentuais abaixo do previsto", "Em linha com o previsto". */
export function textoDiferenca(diferenca: number): string {
  if (diferenca === 0) return t().mudancas.emLinha
  return t().mudancas.diferenca(pontos(diferenca), diferenca < 0)
}

/** Texto curto para tabelas: "−18 p.p.", "+8 p.p." ou "0 p.p.". */
export function formatarPontos(diferenca: number): string {
  const pp = t().comum.pp
  if (diferenca === 0) return `0 ${pp}`
  return `${diferenca < 0 ? '−' : '+'}${Math.abs(diferenca)} ${pp}`
}

/** Converte o que foi digitado em inteiro de 0 a 100, ou nulo se não houver valor utilizável. */
export function lerAvanco(digitado: string): number | null {
  const limpo = digitado.replace('%', '').trim()
  if (limpo === '' || !/^\d{1,3}$/.test(limpo)) return null
  const valor = Number(limpo)
  return valor >= 0 && valor <= 100 ? valor : null
}

/**
 * "O que mudou nesta vistoria", escrito a partir dos dados gravados (não do formulário):
 * ex. "O avanço da etapa passou de 42% para 50%." e "A pendência “Trecho A · Sinalização provisória” foi encerrada."
 */
export function descreverMudancas(v: Vistoria): string[] {
  const m = t().mudancas
  const frases: string[] = []
  frases.push(v.evolucaoPontos > 0 ? m.passou(v.etapaNome, v.avancoAnterior, v.avancoMedido, formatarPontos(v.evolucaoPontos)) : m.permaneceu(v.etapaNome, v.avancoMedido))
  frases.push(m.previsto(textoDiferenca(v.diferencaPrevisto), v.avancoPrevisto))
  if (v.local) frases.push(m.local(v.local.nome))
  for (const mudanca of v.pendencias) {
    const nota = mudanca.nota ? ` ${mudanca.nota.endsWith('.') ? mudanca.nota : `${mudanca.nota}.`}` : ''
    if (mudanca.acao === 'RESOLVIDA') frases.push(m.encerrada(mudanca.titulo) + nota)
    if (mudanca.acao === 'MANTIDA') frases.push(m.continuaAberta(mudanca.titulo) + nota)
    if (mudanca.acao === 'ABERTA') frases.push(m.nova(mudanca.titulo))
  }
  if (v.observacao) frases.push(m.observacao(v.observacao))
  return frases
}

// ---------- Formulário de uma coluna (campo a campo) ----------

/** Máscara de digitação "dd/mm/aaaa": mantém só os dígitos e insere as barras. */
export function mascararData(digitado: string): string {
  const d = digitado.replace(/\D/g, '').slice(0, 8)
  if (d.length <= 2) return d
  if (d.length <= 4) return `${d.slice(0, 2)}/${d.slice(2)}`
  return `${d.slice(0, 2)}/${d.slice(2, 4)}/${d.slice(4)}`
}

/** "02/12/2026" → "2026-12-02"; nulo se a data não existir no calendário (ex.: 31/02). */
export function lerDataBrasileira(texto: string): string | null {
  const partes = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(texto.trim())
  if (!partes) return null
  const [, dia, mes, ano] = partes
  const data = new Date(Date.UTC(Number(ano), Number(mes) - 1, Number(dia)))
  const valida = data.getUTCFullYear() === Number(ano) && data.getUTCMonth() === Number(mes) - 1 && data.getUTCDate() === Number(dia)
  return valida && Number(ano) >= 2000 ? `${ano}-${mes}-${dia}` : null
}

/** Mensagem curta para o campo de data, ou nulo se estiver correta. */
export function erroDaData(texto: string, hoje: string): string | null {
  const v = t().validacao
  if (!texto.trim()) return v.informeData
  const iso = lerDataBrasileira(texto)
  if (!iso) return v.formatoData
  if (iso > hoje) return v.dataFutura
  return null
}

/** Mensagem curta para o avanço acumulado, ou nulo se estiver correto. */
export function erroDoAvanco(digitado: string, avancoAnterior: number | null): string | null {
  const v = t().validacao
  if (digitado.trim() === '') return v.informeAvanco
  const avanco = lerAvanco(digitado)
  if (avanco === null) return v.faixaAvanco
  if (avancoAnterior !== null && avanco < avancoAnterior) return v.menorQueAnterior(avancoAnterior)
  return null
}

/** Uma linha ao lado do campo: "Avanço de 8 pontos percentuais". */
export function textoDoAvanco(evolucao: number): string {
  return evolucao === 0 ? t().validacao.semAvanco : t().validacao.avancoDe(pontos(evolucao))
}
