import type { Acompanhamento, NovaVistoria, Problema, ProjetoDetalhe, ProjetoResumo, Vistoria } from './tipos'

/** Erro com a mensagem em português vinda da API, pronta para exibir ao visitante. */
export class ErroDeApi extends Error {
  constructor(
    mensagem: string,
    readonly status: number,
    readonly campos: Record<string, string> = {},
  ) {
    super(mensagem)
    this.name = 'ErroDeApi'
  }
}

async function requisitar<T>(caminho: string, init?: RequestInit): Promise<T> {
  let resposta: Response
  try {
    resposta = await fetch(`/api${caminho}`, {
      ...init,
      // FormData define o próprio Content-Type (multipart com boundary).
      headers: {
        Accept: 'application/json',
        ...(init?.body && !(init.body instanceof FormData) ? { 'Content-Type': 'application/json' } : {}),
      },
    })
  } catch {
    throw new ErroDeApi('Não foi possível falar com a API. Verifique se ela está em execução.', 0)
  }

  if (!resposta.ok) {
    const problema = (await resposta.json().catch(() => ({}))) as Problema
    const primeiroCampo = problema.campos ? Object.values(problema.campos)[0] : undefined
    throw new ErroDeApi(primeiroCampo ?? problema.detail ?? 'Algo deu errado. Tente novamente.', resposta.status, problema.campos)
  }
  return resposta.status === 204 ? (undefined as T) : ((await resposta.json()) as T)
}

const projeto = (id: string) => `/projetos/${encodeURIComponent(id)}`

export const api = {
  listarProjetos: () => requisitar<ProjetoResumo[]>('/projetos'),
  obterProjeto: (id: string) => requisitar<ProjetoDetalhe>(projeto(id)),

  // Simulação: tudo sob o identificador do projeto.
  acompanhamento: (id: string) => requisitar<Acompanhamento>(`${projeto(id)}/acompanhamento`),
  obterVistoria: (id: string, vistoriaId: number) => requisitar<Vistoria>(`${projeto(id)}/vistorias/${vistoriaId}`),
  registrarVistoria: (id: string, vistoria: NovaVistoria, fotos: Blob[] = [], nomes: string[] = []) => {
    if (fotos.length === 0) {
      return requisitar<Vistoria>(`${projeto(id)}/vistorias`, { method: 'POST', body: JSON.stringify(vistoria) })
    }
    const corpo = new FormData()
    corpo.append('vistoria', new Blob([JSON.stringify(vistoria)], { type: 'application/json' }))
    fotos.forEach((foto, i) => corpo.append('fotos', foto, nomes[i] ?? `foto-${i + 1}.jpg`))
    return requisitar<Vistoria>(`${projeto(id)}/vistorias`, { method: 'POST', body: corpo })
  },
  restaurarDemonstracao: (id: string) => requisitar<void>(`${projeto(id)}/simulacao`, { method: 'DELETE' }),
}

/** Identificação obrigatória de tudo o que vem da simulação. */
export const SELO_SIMULACAO = 'Vistoria simulada · Dados de demonstração'
