<script setup lang="ts">
import type { Foto } from '../api/tipos'
import { t } from '../i18n'

defineProps<{
  foto: Foto
  /** "miniatura" para o cartão da lista; "panoramica" para o topo da ficha. */
  variante: 'miniatura' | 'panoramica'
}>()
</script>

<template>
  <!-- Fotografia com reutilização confirmada: exibe o arquivo com o enquadramento original. -->
  <img
    v-if="foto.arquivo"
    :class="['foto', `foto--${variante}`, { 'foto--inteira': variante === 'panoramica' && !foto.permiteRecorte }]"
    :src="foto.arquivo"
    :alt="foto.textoAlternativo"
    :width="foto.largura ?? undefined"
    :height="foto.altura ?? undefined"
    loading="lazy"
    decoding="async"
  />

  <!-- Sem confirmação de reutilização: nada de foto genérica; o visitante é levado à fonte. -->
  <div v-else-if="variante === 'miniatura'" class="foto-fonte foto-fonte--miniatura" aria-hidden="true">
    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
      <rect x="3" y="5" width="18" height="14" rx="2" />
      <circle cx="9" cy="11" r="1.8" />
      <path d="m21 16-5-5-8 8" />
    </svg>
    <span>{{ t().fotoDocumental.naFonte }}</span>
  </div>

  <div v-else class="foto-fonte foto-fonte--panoramica">
    <svg class="foto-fonte__icone" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="0.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
      <rect x="3" y="5" width="18" height="14" rx="2" />
      <circle cx="9" cy="11" r="1.8" />
      <path d="m21 16-5-5-8 8" />
    </svg>
    <div class="foto-fonte__conteudo">
      <p class="foto-fonte__eyebrow">{{ t().fotoDocumental.registro }}</p>
      <p class="foto-fonte__legenda">{{ foto.legenda }}</p>
      <p v-if="foto.baseReutilizacao" class="foto-fonte__nota">
        {{ t().fotoDocumental.naoConfirmada }} {{ foto.baseReutilizacao }}
      </p>
      <a class="botao botao--primario" :href="foto.fonte.url" target="_blank" rel="noopener noreferrer">
        {{ t().fotoDocumental.verNaFonte }}
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M7 17 17 7M8 7h9v9" />
        </svg>
        <span class="visualmente-oculto">{{ t().comum.novaAba }}</span>
      </a>
    </div>
  </div>
</template>

<style scoped>
.foto {
  width: 100%;
  height: 100%;
}

.foto--miniatura {
  object-fit: cover;
  border-radius: 8px;
}

.foto--panoramica {
  object-fit: cover;
  /* O canal e a paisagem ficam no terço central/inferior das fotos aéreas; o céu é o que se corta. */
  object-position: 50% 62%;
  border-radius: var(--raio-g);
}

/* Sem licença que permita adaptação, a fotografia aparece inteira, com o enquadramento original. */
.foto--inteira {
  object-fit: contain;
  object-position: center;
  background: var(--grafite-900);
}

.foto-fonte--miniatura {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  width: 100%;
  height: 100%;
  border-radius: 8px;
  border: 1px dashed var(--linha-forte);
  background: var(--papel-2);
  color: var(--grafite-500);
  font-size: 11px;
  font-weight: 600;
  text-align: center;
}

.foto-fonte--panoramica {
  position: relative;
  display: flex;
  align-items: center;
  overflow: hidden;
  min-height: 300px;
  padding: clamp(28px, 4vw, 56px);
  border-radius: var(--raio-g);
  color: var(--branco);
  background:
    repeating-linear-gradient(135deg, rgba(255, 255, 255, 0.035) 0 2px, transparent 2px 14px),
    linear-gradient(120deg, var(--grafite-900), #34353a);
}

.foto-fonte__icone {
  position: absolute;
  right: clamp(32px, 6vw, 110px);
  top: 50%;
  width: clamp(180px, 22vw, 300px);
  color: rgba(255, 255, 255, 0.16);
  transform: translateY(-50%) rotate(-6deg);
}

.foto-fonte__conteudo {
  position: relative;
  display: grid;
  gap: 14px;
  max-width: 720px;
  justify-items: start;
}

.foto-fonte__eyebrow {
  color: #ffb27a;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.foto-fonte__legenda {
  font-size: 20px;
  font-weight: 600;
  line-height: 1.4;
}

.foto-fonte__nota {
  color: rgba(255, 255, 255, 0.78);
  font-size: 14px;
}
</style>
