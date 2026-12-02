import { beforeEach, describe, expect, it } from 'vitest'
import type { Vistoria } from '../api/tipos'
import { idioma, t } from '../i18n'
import { en } from '../i18n/en'
import { es } from '../i18n/es'
import { pt } from '../i18n/pt'
import { textoDasCoordenadas, urlGoogleMaps } from './coordenadas'
import {
  descreverMudancas,
  erroDaData,
  erroDoAvanco,
  formatarPontos,
  lerAvanco,
  lerDataBrasileira,
  mascararData,
  textoDiferenca,
  textoDoAvanco,
} from './vistoria'

// O idioma inicial segue o navegador (no Node, inglês); cada teste parte do português.
beforeEach(() => {
  idioma.value = 'pt'
})

describe('medição em relação ao previsto', () => {
  it('de 42% para 50% com 60% previstos', () => {
    expect(textoDoAvanco(50 - 42)).toBe('Avanço de 8 pontos percentuais')
    expect(textoDiferenca(50 - 60)).toBe('10 pontos percentuais abaixo do previsto')
  })

  it('usa o singular e reconhece medição igual ou acima', () => {
    expect(textoDiferenca(-1)).toBe('1 ponto percentual abaixo do previsto')
    expect(textoDiferenca(5)).toBe('5 pontos percentuais acima do previsto')
    expect(textoDiferenca(0)).toBe('Em linha com o previsto')
    expect(textoDoAvanco(1)).toBe('Avanço de 1 ponto percentual')
    expect(textoDoAvanco(0)).toBe('Sem avanço desde a medição anterior')
  })

  it('formata pontos com o sinal matemático', () => {
    expect(formatarPontos(-18)).toBe('−18 p.p.')
    expect(formatarPontos(8)).toBe('+8 p.p.')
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

  it('escreve o mesmo resumo em inglês e em espanhol', () => {
    idioma.value = 'en'
    expect(descreverMudancas(vistoria)[0]).toBe('Progress on “Trecho A · Revestimento e acabamentos do túnel” went from 42% to 50% (+8 pp).')
    expect(descreverMudancas(vistoria)[1]).toBe('10 percentage points below plan (60% planned for the stage).')
    idioma.value = 'es'
    expect(descreverMudancas(vistoria)[3]).toBe('El pendiente «Trecho A · Sinalização provisória» se cerró. Placa reposta.')
  })
})

describe('coordenadas', () => {
  it('monta o link oficial do Google Maps com ponto decimal, na ordem latitude, longitude', () => {
    expect(urlGoogleMaps(-3.73008, -38.51771)).toBe('https://www.google.com/maps/search/?api=1&query=-3.73008%2C-38.51771')
    expect(textoDasCoordenadas(-3.73008, -38.51771)).toBe('-3.73008, -38.51771')
  })

  it('não depende do idioma para o separador decimal', () => {
    idioma.value = 'es'
    expect(urlGoogleMaps(-7.1, -34.8)).toBe('https://www.google.com/maps/search/?api=1&query=-7.10000%2C-34.80000')
  })
})

describe('formulário de uma coluna', () => {
  it('aceita avanço inteiro de 0 a 100 e recusa o resto', () => {
    expect(lerAvanco(' 50% ')).toBe(50)
    for (const invalido of ['', '5,5', '-3', '101', 'abc']) expect(lerAvanco(invalido)).toBeNull()
  })

  it('mascara e lê a data no formato dia/mês/ano', () => {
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

  it('valida no idioma escolhido', () => {
    idioma.value = 'en'
    expect(erroDoAvanco('40', 42)).toBe('Cannot be lower than the previous measurement (42%).')
    expect(textoDoAvanco(8)).toBe('Progress of 8 percentage points')
    idioma.value = 'es'
    expect(erroDaData('03/12/2026', '2026-12-02')).toBe('La fecha no puede estar en el futuro.')
    expect(t().validacao.formatoData).toBe('Usa el formato dd/mm/aaaa.')
  })
})

describe('dicionários', () => {
  /** Mesmas chaves em todos os idiomas (o TypeScript já garante; aqui também em tempo de execução). */
  const chaves = (o: object, prefixo = ''): string[] =>
    Object.entries(o).flatMap(([k, v]) => (v && typeof v === 'object' ? chaves(v, `${prefixo}${k}.`) : [`${prefixo}${k}`]))

  it('inglês e espanhol têm exatamente as chaves do português', () => {
    expect(chaves(en).sort()).toEqual(chaves(pt).sort())
    expect(chaves(es).sort()).toEqual(chaves(pt).sort())
  })

  it('nenhum texto de inglês ou espanhol ficou vazio, exceto o aviso que só existe fora do português', () => {
    const vazios = (o: object, prefixo = ''): string[] =>
      Object.entries(o).flatMap(([k, v]) => (v && typeof v === 'object' ? vazios(v, `${prefixo}${k}.`) : v === '' ? [`${prefixo}${k}`] : []))
    expect(vazios(en)).toEqual([])
    expect(vazios(es)).toEqual([])
    expect(vazios(pt)).toEqual(['comum.conteudoEmPortugues'])
  })
})
