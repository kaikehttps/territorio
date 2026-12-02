<script setup lang="ts">
import { computed } from 'vue'
import type { ProjetoResumo } from '../api/tipos'
import { t } from '../i18n'

const props = defineProps<{ projeto: ProjetoResumo; selecionado: boolean; localAtivoId: number | null }>()
defineEmits<{ selecionar: []; selecionarLocal: [localId: number] }>()

const pendencias = computed(() => props.projeto.simulacao.pendenciasAbertas)
const rotuloPendencias = computed(() => t().mapa.pendencias(pendencias.value))
</script>

<template>
  <li class="item" :class="{ 'item--selecionado': selecionado }">
    <button type="button" class="item__projeto" :aria-pressed="selecionado" @click="$emit('selecionar')">
      <span class="item__texto">
        <span class="item__nome">{{ projeto.nome }}</span>
        <span class="item__municipio">{{ projeto.municipio }}, {{ projeto.uf }}</span>
      </span>
      <span v-if="pendencias > 0" class="item__pendencias" :title="rotuloPendencias">
        <span aria-hidden="true">{{ pendencias }}</span>
        <span class="visualmente-oculto">{{ rotuloPendencias }}</span>
      </span>
    </button>

    <div v-if="selecionado" class="item__expandido">
      <ul v-if="projeto.locais.length > 1" class="item__locais" :aria-label="t().lista.locaisDe(projeto.nome)">
        <li v-for="local in projeto.locais" :key="local.id">
          <button
            type="button"
            class="item__local"
            :aria-pressed="local.id === localAtivoId"
            @click="$emit('selecionarLocal', local.id)"
          >
            <span class="item__ponto" aria-hidden="true"></span>
            <span>
              {{ local.nome }}
              <span v-if="local.precisao === 'APROXIMADA'" class="item__precisao">{{ t().lista.aproximado }}</span>
              <span v-else-if="local.precisao === 'MUNICIPAL'" class="item__precisao">{{ t().lista.municipio }}</span>
            </span>
          </button>
        </li>
      </ul>
      <RouterLink :to="{ name: 'projeto', params: { id: projeto.id } }" class="item__ver">
        {{ t().lista.verProjeto }}<span class="visualmente-oculto">: {{ projeto.nome }}</span>
      </RouterLink>
    </div>
  </li>
</template>

<style scoped>
.item {
  list-style: none;
  border: 1px solid var(--linha);
  border-radius: var(--raio);
  background: var(--superficie);
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.item:hover {
  border-color: var(--linha-forte);
}

.item--selecionado {
  border-color: var(--laranja);
  box-shadow: 0 0 0 1px var(--laranja), 0 6px 18px rgba(232, 113, 12, 0.14);
}

.item__projeto {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  width: 100%;
  min-height: 60px;
  padding: 10px 14px;
  border: 0;
  border-radius: var(--raio);
  background: none;
  text-align: left;
}

.item__texto {
  display: grid;
  gap: 2px;
  min-width: 0;
}

.item__nome {
  font-size: 15.5px;
  font-weight: 800;
  line-height: 1.25;
  letter-spacing: -0.01em;
}

.item__municipio {
  color: var(--tinta-suave);
  font-size: 13.5px;
  font-weight: 600;
}

.item__pendencias {
  display: grid;
  flex: none;
  place-items: center;
  min-width: 26px;
  height: 26px;
  padding: 0 7px;
  border-radius: 999px;
  background: var(--alerta);
  color: var(--branco);
  font-size: 13px;
  font-weight: 800;
}

.item__expandido {
  display: grid;
  gap: 4px;
  padding: 0 10px 8px;
}

.item__locais {
  display: grid;
  gap: 2px;
  margin: 0;
  padding: 6px 0 0;
  border-top: 1px solid var(--laranja-borda);
}

.item__locais li {
  list-style: none;
}

.item__local {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 44px;
  padding: 6px 8px;
  border: 0;
  border-radius: 8px;
  background: none;
  font-size: 14.5px;
  font-weight: 600;
  text-align: left;
}

.item__local:hover {
  background: var(--papel);
}

.item__local[aria-pressed='true'] {
  background: var(--laranja-fundo);
  font-weight: 800;
}

.item__ponto {
  flex: none;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: var(--superficie);
  border: 3px solid var(--laranja);
}

.item__local[aria-pressed='true'] .item__ponto {
  background: var(--laranja);
  border-color: var(--laranja-forte);
}

.item__precisao {
  margin-left: 4px;
  color: var(--tinta-suave);
  font-size: 12px;
  font-weight: 600;
}

.item__ver {
  justify-self: start;
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  padding: 0 8px;
  color: var(--laranja-tinta);
  font-size: 14px;
  font-weight: 700;
  text-decoration: underline;
  text-underline-offset: 3px;
}
</style>
