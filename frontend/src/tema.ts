import { ref, watch } from 'vue'

export type Tema = 'claro' | 'escuro'

const CHAVE = 'territorio:tema'

/** Escolha salva do visitante; sem ela, segue a preferência do sistema operacional. */
function temaInicial(): Tema {
  try {
    const salvo = localStorage.getItem(CHAVE)
    if (salvo === 'claro' || salvo === 'escuro') return salvo
  } catch {
    // Sem armazenamento disponível.
  }
  return typeof window !== 'undefined' && window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'escuro' : 'claro'
}

export const tema = ref<Tema>(temaInicial())

export function alternarTema(): void {
  tema.value = tema.value === 'escuro' ? 'claro' : 'escuro'
  try {
    localStorage.setItem(CHAVE, tema.value)
  } catch {
    // A escolha vale só para esta visita.
  }
}

watch(
  tema,
  (atual) => {
    if (typeof document === 'undefined') return
    document.documentElement.dataset.tema = atual
    document.querySelector('meta[name="theme-color"]')?.setAttribute('content', atual === 'escuro' ? '#111214' : '#232426')
  },
  { immediate: true },
)
