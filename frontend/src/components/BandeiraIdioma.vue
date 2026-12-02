<script setup lang="ts">
import { useId } from 'vue'
import type { Idioma } from '../i18n'

/**
 * Bandeiras desenhadas em SVG (o Windows não exibe emojis de bandeira).
 * Português: Brasil · Inglês: Reino Unido (datas em dia/mês/ano) · Espanhol: Espanha.
 */
defineProps<{ idioma: Idioma }>()

// Cada instância precisa de ids próprios para os recortes da bandeira do Reino Unido.
const id = useId()
</script>

<template>
  <span class="bandeira" aria-hidden="true">
    <svg v-if="idioma === 'pt'" viewBox="0 0 28 20" preserveAspectRatio="xMidYMid slice">
      <rect width="28" height="20" fill="#009c3b" />
      <path d="M14 2.4 25.4 10 14 17.6 2.6 10Z" fill="#ffdf00" />
      <circle cx="14" cy="10" r="4.7" fill="#002776" />
      <path d="M9.45 9.05c3.1-.9 6.6-.45 9.05 1.5" fill="none" stroke="#fff" stroke-width="0.95" />
    </svg>

    <svg v-else-if="idioma === 'en'" viewBox="0 0 60 30" preserveAspectRatio="xMidYMid slice">
      <clipPath :id="`${id}-a`"><path d="M0 0v30h60V0z" /></clipPath>
      <clipPath :id="`${id}-b`"><path d="M30 15h30v15zv15H0zH0V0zV0h30z" /></clipPath>
      <g :clip-path="`url(#${id}-a)`">
        <path d="M0 0v30h60V0z" fill="#012169" />
        <path d="M0 0l60 30m0-30L0 30" stroke="#fff" stroke-width="6" />
        <path d="M0 0l60 30m0-30L0 30" :clip-path="`url(#${id}-b)`" stroke="#c8102e" stroke-width="4" />
        <path d="M30 0v30M0 15h60" stroke="#fff" stroke-width="10" />
        <path d="M30 0v30M0 15h60" stroke="#c8102e" stroke-width="6" />
      </g>
    </svg>

    <svg v-else viewBox="0 0 30 20" preserveAspectRatio="xMidYMid slice">
      <rect width="30" height="20" fill="#aa151b" />
      <rect y="5" width="30" height="10" fill="#f1bf00" />
    </svg>
  </span>
</template>

<style scoped>
.bandeira {
  display: inline-block;
  flex: none;
  width: 24px;
  height: 17px;
  overflow: hidden;
  border-radius: 3px;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.18);
  line-height: 0;
}

.bandeira svg {
  width: 100%;
  height: 100%;
}
</style>
