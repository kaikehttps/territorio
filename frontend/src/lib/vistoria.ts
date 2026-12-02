import type { Vistoria } from '../api/tipos'

/**
 * Regras da prévia e do resumo da vistoria. A API recalcula tudo ao salvar; estas funções existem para
 * a prévia reagir a cada tecla e para escrever "o que mudou" a partir do que foi gravado.
 */

/** "8 pontos percentuais" ou "1 ponto percentual". */
export function pontos(n: number): string {
  const modulo = Math.abs(n)
  return `${modulo} ${modulo === 1 ? 'ponto percentual' : 'pontos percentuais'}`
}

/** Relação com o previsto: "10 pontos percentuais abaixo do previsto", "Em linha com o previsto". */
export function textoDiferenca(diferenca: number): string {
  if (diferenca === 0) return 'Em linha com o previsto'
  return `${pontos(diferenca)} ${diferenca < 0 ? 'abaixo' : 'acima'} do previsto`
}

/** Evolução desde a última medição: "Avançou 8 pontos percentuais desde a última medição". */
export function textoEvolucao(evolucao: number): string {
  if (evolucao === 0) return 'Sem avanço desde a última medição'
  return `Avançou ${pontos(evolucao)} desde a última medição`
}

/** Texto curto para tabelas: "−18 p.p.", "+8 p.p." ou "0 p.p.". */
export function formatarPontos(diferenca: number): string {
  if (diferenca === 0) return '0 p.p.'
  return `${diferenca < 0 ? '−' : '+'}${Math.abs(diferenca)} p.p.`
}

/** Converte o que foi digitado em inteiro de 0 a 100, ou nulo se não houver valor utilizável. */
export function lerAvanco(digitado: string): number | null {
  const limpo = digitado.replace('%', '').trim()
  if (limpo === '' || !/^\d{1,3}$/.test(limpo)) return null
  const valor = Number(limpo)
  return valor >= 0 && valor <= 100 ? valor : null
}

export interface EntradaDeValidacao {
  avancoDigitado: string
  data: string
  avancoAnterior: number
  hoje: string
  etapaId: string
}

/** Primeiro problema encontrado, ou nulo se a vistoria pode ser salva. */
export function validarVistoria({ avancoDigitado, data, avancoAnterior, hoje, etapaId }: EntradaDeValidacao): string | null {
  if (!data) return 'Informe a data da vistoria.'
  if (data > hoje) return 'A data da vistoria não pode estar no futuro.'
  if (!etapaId) return 'Escolha a etapa ou o trecho.'
  if (avancoDigitado.trim() === '') return 'Informe o avanço acumulado da etapa.'
  const avanco = lerAvanco(avancoDigitado)
  if (avanco === null) return 'O avanço acumulado deve ser um número inteiro entre 0% e 100%.'
  if (avanco < avancoAnterior) return `O avanço acumulado não pode ser menor que a medição anterior desta etapa (${avancoAnterior}%).`
  return null
}

/** Resumo das decisões sobre pendências para a prévia: "1 resolvida nesta visita · 1 nova". */
export function resumoDasPendencias(resolvidas: number, mantidas: number, novas: number): string {
  const partes: string[] = []
  if (resolvidas) partes.push(`${resolvidas} ${resolvidas === 1 ? 'resolvida' : 'resolvidas'} nesta visita`)
  if (mantidas) partes.push(`${mantidas} ${mantidas === 1 ? 'continua pendente' : 'continuam pendentes'}`)
  if (novas) partes.push(`${novas} ${novas === 1 ? 'nova' : 'novas'}`)
  return partes.length ? partes.join(' · ') : 'Nenhuma alteração'
}

/**
 * "O que mudou nesta vistoria", escrito a partir dos dados gravados (não do formulário):
 * ex. "O avanço da etapa passou de 42% para 50%." e "A pendência “Trecho A · Sinalização provisória” foi encerrada."
 */
export function descreverMudancas(v: Vistoria): string[] {
  const frases: string[] = []
  if (v.evolucaoPontos > 0) {
    frases.push(`O avanço da etapa “${v.etapaNome}” passou de ${v.avancoAnterior}% para ${v.avancoMedido}% (${formatarPontos(v.evolucaoPontos)}).`)
  } else {
    frases.push(`O avanço da etapa “${v.etapaNome}” permaneceu em ${v.avancoMedido}%.`)
  }
  frases.push(`${textoDiferenca(v.diferencaPrevisto)} (${v.avancoPrevisto}% previstos para a etapa).`)
  if (v.local) frases.push(`Local da vistoria: ${v.local.nome}.`)
  for (const m of v.pendencias) {
    const nota = m.nota ? ` ${m.nota.endsWith('.') ? m.nota : `${m.nota}.`}` : ''
    if (m.acao === 'RESOLVIDA') frases.push(`A pendência “${m.titulo}” foi encerrada.${nota}`)
    if (m.acao === 'MANTIDA') frases.push(`A pendência “${m.titulo}” continua aberta.${nota}`)
    if (m.acao === 'ABERTA') frases.push(`Nova pendência registrada: “${m.titulo}”.`)
  }
  if (v.observacao) frases.push(`Observação: ${v.observacao}`)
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
  if (!texto.trim()) return 'Informe a data.'
  const iso = lerDataBrasileira(texto)
  if (!iso) return 'Use o formato dd/mm/aaaa.'
  if (iso > hoje) return 'A data não pode estar no futuro.'
  return null
}

/** Mensagem curta para o avanço acumulado, ou nulo se estiver correto. */
export function erroDoAvanco(digitado: string, avancoAnterior: number | null): string | null {
  if (digitado.trim() === '') return 'Informe o avanço acumulado.'
  const avanco = lerAvanco(digitado)
  if (avanco === null) return 'Use um número inteiro de 0 a 100.'
  if (avancoAnterior !== null && avanco < avancoAnterior) return `Não pode ser menor que a medição anterior (${avancoAnterior}%).`
  return null
}

/** Uma linha ao lado do campo: "Avanço de 8 pontos percentuais". */
export function textoDoAvanco(evolucao: number): string {
  return evolucao === 0 ? 'Sem avanço desde a medição anterior' : `Avanço de ${pontos(evolucao)}`
}
