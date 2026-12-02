import { describe, expect, it } from 'vitest'
import type { Vistoria } from '../api/tipos'
import { urlGoogleMaps, textoDasCoordenadas } from './coordenadas'
import {
  descreverMudancas,
  erroDaData,
  erroDoAvanco,
  formatarPontos,
  lerAvanco,
  lerDataBrasileira,
  mascararData,
  resumoDasPendencias,
  textoDiferenca,
  textoDoAvanco,
  textoEvolucao,
  validarVistoria,
} from './vistoria'

describe('prévia da medição', () => {
  it('de 42% para 50% com 60% previstos', () => {
    expect(textoEvolucao(50 - 42)).toBe('Avançou 8 pontos percentuais desde a última medição')
    expect(textoDiferenca(50 - 60)).toBe('10 pontos percentuais abaixo do previsto')
  })

  it('usa o singular e reconhece medição igual ou acima', () => {
    expect(textoDiferenca(-1)).toBe('1 ponto percentual abaixo do previsto')
    expect(textoDiferenca(5)).toBe('5 pontos percentuais acima do previsto')
    expect(textoDiferenca(0)).toBe('Em linha com o previsto')
    expect(textoEvolucao(0)).toBe('Sem avanço desde a última medição')
  })

  it('formata pontos com o sinal matemático', () => {
    expect(formatarPontos(-18)).toBe('−18 p.p.')
    expect(formatarPontos(8)).toBe('+8 p.p.')
  })

  it('resume as decisões sobre pendências', () => {
    expect(resumoDasPendencias(1, 0, 0)).toBe('1 resolvida nesta visita')
    expect(resumoDasPendencias(0, 2, 1)).toBe('2 continuam pendentes · 1 nova')
    expect(resumoDasPendencias(0, 0, 0)).toBe('Nenhuma alteração')
  })
})

describe('lerAvanco e validarVistoria', () => {
  it('aceita inteiros de 0 a 100 e recusa o resto', () => {
    expect(lerAvanco(' 50% ')).toBe(50)
    for (const invalido of ['', '5,5', '-3', '101', 'abc']) expect(lerAvanco(invalido)).toBeNull()
  })

  const base = { avancoDigitado: '50', data: '2026-12-02', avancoAnterior: 42, hoje: '2026-12-02', etapaId: 'll-trecho-a-revestimento' }

  it('libera uma vistoria válida e explica cada recusa', () => {
    expect(validarVistoria(base)).toBeNull()
    expect(validarVistoria({ ...base, avancoDigitado: '30' })).toBe('O avanço acumulado não pode ser menor que a medição anterior desta etapa (42%).')
    expect(validarVistoria({ ...base, avancoDigitado: '120' })).toBe('O avanço acumulado deve ser um número inteiro entre 0% e 100%.')
    expect(validarVistoria({ ...base, data: '2026-12-03' })).toBe('A data da vistoria não pode estar no futuro.')
    expect(validarVistoria({ ...base, etapaId: '' })).toBe('Escolha a etapa ou o trecho.')
  })
})

describe('o que mudou nesta vistoria', () => {
  const vistoria: Vistoria = {
    id: 9, dataVistoria: '2026-12-02', registradaEm: '2026-12-02T12:00:00Z', inicial: false,
    local: { id: 1, nome: 'Estação Colégio Militar', precisao: 'EXATA' },
    etapaId: 'll-trecho-a-revestimento', etapaNome: 'Trecho A · Revestimento e acabamentos do túnel',
    avancoAnterior: 42, avancoMedido: 50, avancoPrevisto: 60, evolucaoPontos: 8, diferencaPrevisto: -10,
    observacao: null,
    fotos: [],
    pendencias: [{ pendenciaId: 1, titulo: 'Trecho A · Sinalização provisória', acao: 'RESOLVIDA', nota: 'Placa reposta' }],
  }

  it('descreve medição, local e pendência encerrada a partir dos dados gravados', () => {
    expect(descreverMudancas(vistoria)).toEqual([
      'O avanço da etapa “Trecho A · Revestimento e acabamentos do túnel” passou de 42% para 50% (+8 p.p.).',
      '10 pontos percentuais abaixo do previsto (60% previstos para a etapa).',
      'Local da vistoria: Estação Colégio Militar.',
      'A pendência “Trecho A · Sinalização provisória” foi encerrada. Placa reposta.',
    ])
  })
})

describe('coordenadas', () => {
  it('monta o link oficial do Google Maps com ponto decimal, na ordem latitude, longitude', () => {
    expect(urlGoogleMaps(-3.73008, -38.51771)).toBe('https://www.google.com/maps/search/?api=1&query=-3.73008%2C-38.51771')
    expect(textoDasCoordenadas(-3.73008, -38.51771)).toBe('-3.73008, -38.51771')
  })

  it('não depende do idioma do navegador para o separador decimal', () => {
    expect(urlGoogleMaps(-7.1, -34.8)).toBe('https://www.google.com/maps/search/?api=1&query=-7.10000%2C-34.80000')
  })
})

describe('formulário de uma coluna', () => {
  it('mascara e lê a data no formato brasileiro', () => {
    expect(mascararData('02122026')).toBe('02/12/2026')
    expect(mascararData('0212')).toBe('02/12')
    expect(lerDataBrasileira('02/12/2026')).toBe('2026-12-02')
    expect(lerDataBrasileira('31/02/2026')).toBeNull()
    expect(lerDataBrasileira('2026-12-02')).toBeNull()
  })

  it('valida a data campo a campo', () => {
    expect(erroDaData('02/12/2026', '2026-12-02')).toBeNull()
    expect(erroDaData('03/12/2026', '2026-12-02')).toBe('A data não pode estar no futuro.')
    expect(erroDaData('', '2026-12-02')).toBe('Informe a data.')
    expect(erroDaData('2/12/26', '2026-12-02')).toBe('Use o formato dd/mm/aaaa.')
  })

  it('valida o avanço de 0 a 100 e a medição anterior', () => {
    expect(erroDoAvanco('', 42)).toBe('Informe o avanço acumulado.')
    expect(erroDoAvanco('120', 42)).toBe('Use um número inteiro de 0 a 100.')
    expect(erroDoAvanco('40', 42)).toBe('Não pode ser menor que a medição anterior (42%).')
    expect(erroDoAvanco('50', 42)).toBeNull()
    expect(erroDoAvanco('0', null)).toBeNull()
  })

  it('resume o avanço numa linha', () => {
    expect(textoDoAvanco(8)).toBe('Avanço de 8 pontos percentuais')
    expect(textoDoAvanco(1)).toBe('Avanço de 1 ponto percentual')
    expect(textoDoAvanco(0)).toBe('Sem avanço desde a medição anterior')
  })
})
