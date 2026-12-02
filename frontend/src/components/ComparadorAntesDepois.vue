<script setup lang="ts">
import { computed, ref } from 'vue'
import type { Foto } from '../api/tipos'

const props = defineProps<{ antes: Foto; depois: Foto; rotulo: string }>()

/** Quanto da imagem "Antes" está visível, da esquerda para a direita (0–100). */
const posicao = ref(50)
const arrastando = ref(false)
const palco = ref<HTMLDivElement | null>(null)

const arredondada = computed(() => Math.round(posicao.value))
const textoDoValor = computed(() => `${arredondada.value}% antes, ${100 - arredondada.value}% depois`)
const proporcao = computed(() => `${props.depois.largura ?? 16} / ${props.depois.altura ?? 9}`)

function limitar(valor: number): number {
  return Math.min(100, Math.max(0, valor))
}

function moverPara(eventoX: number): void {
  const caixa = palco.value?.getBoundingClientRect()
  if (!caixa || caixa.width === 0) return
  posicao.value = limitar(((eventoX - caixa.left) / caixa.width) * 100)
}

function iniciar(evento: PointerEvent): void {
  arrastando.value = true
  ;(evento.currentTarget as HTMLElement).setPointerCapture(evento.pointerId)
  moverPara(evento.clientX)
}

function arrastar(evento: PointerEvent): void {
  if (arrastando.value) moverPara(evento.clientX)
}

function encerrar(): void {
  arrastando.value = false
}

function teclado(evento: KeyboardEvent): void {
  const passo = evento.shiftKey ? 10 : 2
  const comandos: Record<string, () => void> = {
    ArrowLeft: () => (posicao.value = limitar(posicao.value - passo)),
    ArrowDown: () => (posicao.value = limitar(posicao.value - passo)),
    ArrowRight: () => (posicao.value = limitar(posicao.value + passo)),
    ArrowUp: () => (posicao.value = limitar(posicao.value + passo)),
    PageDown: () => (posicao.value = limitar(posicao.value - 10)),
    PageUp: () => (posicao.value = limitar(posicao.value + 10)),
    Home: () => (posicao.value = 0),
    End: () => (posicao.value = 100),
  }
  const comando = comandos[evento.key]
  if (comando) {
    evento.preventDefault()
    comando()
  }
}
</script>

<template>
  <figure class="comparador">
    <div class="comparador__moldura">
      <div
        ref="palco"
        class="comparador__palco"
        :class="{ 'comparador__palco--arrastando': arrastando }"
        :style="{ aspectRatio: proporcao }"
        @pointerdown="iniciar"
        @pointermove="arrastar"
        @pointerup="encerrar"
        @pointercancel="encerrar"
      >
        <!-- Cada imagem usa "contain": nenhum enquadramento original é cortado. -->
        <img class="comparador__imagem" :src="depois.arquivo ?? ''" :alt="depois.textoAlternativo" draggable="false" />
        <img
          class="comparador__imagem"
          :src="antes.arquivo ?? ''"
          :alt="antes.textoAlternativo"
          draggable="false"
          :style="{ clipPath: `inset(0 ${100 - posicao}% 0 0)` }"
        />

        <span class="comparador__chip comparador__chip--antes" aria-hidden="true">Antes</span>
        <span class="comparador__chip comparador__chip--depois" aria-hidden="true">Depois</span>

        <div class="comparador__linha" :style="{ left: `${posicao}%` }">
          <button
            type="button"
            class="comparador__alca"
            role="slider"
            :aria-label="`Comparador antes e depois: ${rotulo}`"
            aria-orientation="horizontal"
            aria-valuemin="0"
            aria-valuemax="100"
            :aria-valuenow="arredondada"
            :aria-valuetext="textoDoValor"
            @keydown="teclado"
          >
            <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="m9 7-5 5 5 5M15 7l5 5-5 5" />
            </svg>
          </button>
        </div>
      </div>
    </div>
    <p class="comparador__dica">Arraste a divisória, clique na imagem ou use as setas do teclado (Shift para passos maiores).</p>
  </figure>
</template>

<style scoped>
.comparador {
  margin: 0;
}

.comparador__moldura {
  display: grid;
  place-items: center;
  padding: 20px;
  border-radius: var(--raio-g);
  background: var(--grafite-900);
}

/* A altura é limitada; a largura segue a proporção da fotografia original. */
.comparador__palco {
  position: relative;
  width: min(100%, calc(440px * 891 / 501));
  overflow: hidden;
  border-radius: 8px;
  background: var(--grafite-950);
  cursor: ew-resize;
  touch-action: pan-y;
  user-select: none;
}

.comparador__imagem {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: contain;
  pointer-events: none;
}

.comparador__chip {
  position: absolute;
  top: 12px;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(35, 36, 38, 0.82);
  color: var(--branco);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  pointer-events: none;
}

.comparador__chip--antes {
  left: 12px;
}

.comparador__chip--depois {
  right: 12px;
  background: var(--laranja-forte);
}

.comparador__linha {
  position: absolute;
  top: 0;
  bottom: 0;
  width: 3px;
  margin-left: -1.5px;
  background: var(--branco);
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.25);
}

.comparador__alca {
  position: absolute;
  top: 50%;
  left: 50%;
  display: grid;
  place-items: center;
  width: 46px;
  height: 46px;
  padding: 0;
  border: 3px solid var(--branco);
  border-radius: 50%;
  background: var(--laranja-forte);
  color: var(--branco);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.4);
  transform: translate(-50%, -50%);
  cursor: ew-resize;
}

.comparador__alca:focus-visible {
  outline: 3px solid var(--branco);
  outline-offset: 3px;
  box-shadow: 0 0 0 6px var(--laranja-forte), 0 2px 10px rgba(0, 0, 0, 0.4);
}

.comparador__palco--arrastando .comparador__alca {
  transform: translate(-50%, -50%) scale(1.08);
}

.comparador__dica {
  margin-top: 10px;
  color: var(--tinta-suave);
  font-size: 13px;
}
</style>
