import { ref, watch } from 'vue'
import { en } from './en'
import { es } from './es'
import { pt, type Mensagens } from './pt'

export type Idioma = 'pt' | 'en' | 'es'

export interface OpcaoDeIdioma {
  codigo: Idioma
  /** Nome no próprio idioma, como aparece no seletor. */
  nome: string
  /** Etiqueta BCP 47 para o atributo lang e para o Intl. */
  etiqueta: string
}

export const IDIOMAS: OpcaoDeIdioma[] = [
  { codigo: 'pt', nome: 'Português', etiqueta: 'pt-BR' },
  { codigo: 'en', nome: 'English', etiqueta: 'en-GB' },
  { codigo: 'es', nome: 'Español', etiqueta: 'es-ES' },
]

const DICIONARIOS: Record<Idioma, Mensagens> = { pt, en, es }
const CHAVE = 'territorio:idioma'

function idiomaInicial(): Idioma {
  try {
    const salvo = localStorage.getItem(CHAVE)
    if (salvo === 'pt' || salvo === 'en' || salvo === 'es') return salvo
  } catch {
    // Sem armazenamento: segue para o idioma do navegador.
  }
  const doNavegador = typeof navigator !== 'undefined' ? navigator.language.toLowerCase() : ''
  if (doNavegador.startsWith('es')) return 'es'
  if (doNavegador.startsWith('en')) return 'en'
  return 'pt'
}

/** Idioma atual da interface. Trocar o valor re-renderiza todos os textos. */
export const idioma = ref<Idioma>(idiomaInicial())

/** Textos do idioma atual. Usado nos templates (`t().mapa.verLista`) e no código; é reativo. */
export function t(): Mensagens {
  return DICIONARIOS[idioma.value]
}

export function etiquetaDoIdioma(): string {
  return IDIOMAS.find((i) => i.codigo === idioma.value)!.etiqueta
}

export function trocarIdioma(novo: Idioma): void {
  idioma.value = novo
}

watch(
  idioma,
  (atual) => {
    try {
      localStorage.setItem(CHAVE, atual)
    } catch {
      // A escolha vale só para esta visita.
    }
    if (typeof document !== 'undefined') document.documentElement.lang = IDIOMAS.find((i) => i.codigo === atual)!.etiqueta
  },
  { immediate: true },
)
