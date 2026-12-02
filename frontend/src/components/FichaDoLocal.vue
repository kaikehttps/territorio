<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import type { LocalDoProjeto, ProjetoResumo } from '../api/tipos'
import { ROTULO_PRECISAO, formatarCoordenada, textoDasCoordenadas, urlGoogleMaps } from '../lib/coordenadas'
import { formatarData } from '../lib/formato'
import type { DataDaImagem } from '../map/dataDaImagem'

const props = defineProps<{
  projeto: ProjetoResumo
  local: LocalDoProjeto
  dataDaImagem: DataDaImagem | null | 'carregando'
  /** Verdadeiro quando o fundo exibido no ponto é a imagem de satélite. */
  satelite: boolean
  inclinado: boolean
  /** O navegador suporta a inclinação 3D (WebGL com relevo). */
  podeInclinar: boolean
}>()

const emit = defineEmits<{
  fechar: []
  inclinar: []
  /** A altura da ficha mudou (detalhes abertos ou fechados): o mapa reposiciona o ponto acima dela. */
  redimensionar: []
}>()

const detalhesAbertos = ref(false)
const mensagemCopia = ref('')
const titulo = ref<HTMLElement | null>(null)

const coordenadas = computed(() => textoDasCoordenadas(props.local.latitude, props.local.longitude))
const linkGoogleMaps = computed(() => urlGoogleMaps(props.local.latitude, props.local.longitude))
const municipal = computed(() => props.local.precisao === 'MUNICIPAL')

// A vistoria leva projeto e local; referência municipal não é um ponto de vistoria, então vai sem local.
const rotaDaVistoria = computed(() => ({
  name: 'vistoria',
  params: { id: props.projeto.id },
  query: municipal.value ? {} : { local: String(props.local.id) },
}))

watch(
  () => props.local.id,
  () => {
    mensagemCopia.value = ''
  },
)

watch(detalhesAbertos, async () => {
  await nextTick()
  emit('redimensionar')
})

async function copiar(): Promise<void> {
  try {
    await navigator.clipboard.writeText(coordenadas.value)
    mensagemCopia.value = 'Coordenadas copiadas.'
  } catch {
    mensagemCopia.value = `Não foi possível copiar. Selecione o texto: ${coordenadas.value}`
  }
}

defineExpose({ focar: () => titulo.value?.focus({ preventScroll: true }) })
</script>

<template>
  <section class="ficha" aria-labelledby="ficha-local-titulo" @keydown.esc="emit('fechar')">
    <div class="ficha__topo">
      <div class="ficha__identidade">
        <p class="ficha__projeto">{{ projeto.nome }}</p>
        <h2 id="ficha-local-titulo" ref="titulo" class="ficha__titulo" tabindex="-1">{{ local.nome }}</h2>
        <p class="ficha__municipio">
          {{ local.municipio }}, {{ local.uf }}
          <span v-if="local.precisao !== 'EXATA'" class="ficha__precisao">{{ ROTULO_PRECISAO[local.precisao] }}</span>
        </p>
      </div>
      <button type="button" class="ficha__fechar" aria-label="Fechar ficha do local" @click="emit('fechar')">
        <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" aria-hidden="true"><path d="M6 6l12 12M18 6 6 18" /></svg>
      </button>
    </div>

    <div class="ficha__acoes">
      <RouterLink :to="rotaDaVistoria" class="botao botao--primario ficha__vistoria">Simular vistoria</RouterLink>
      <button
        type="button"
        class="botao botao--contorno"
        :aria-expanded="detalhesAbertos"
        aria-controls="ficha-local-detalhes"
        @click="detalhesAbertos = !detalhesAbertos"
      >
        Detalhes do local
        <svg class="ficha__seta" :class="{ 'ficha__seta--aberta': detalhesAbertos }" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6" /></svg>
      </button>
    </div>

    <div v-show="detalhesAbertos" id="ficha-local-detalhes" class="ficha__detalhes">
      <p v-if="municipal" class="ficha__descricao">Só o município está confirmado na fonte. A vistoria pede um ponto documentado.</p>
      <p v-else-if="local.descricao" class="ficha__descricao">{{ local.descricao }}</p>

      <div class="ficha__coordenadas">
        <p>
          <span class="ficha__rotulo">Latitude, longitude</span>
          <span class="ficha__valor">{{ formatarCoordenada(local.latitude) }}, {{ formatarCoordenada(local.longitude) }}</span>
        </p>
        <button type="button" class="botao botao--contorno ficha__copiar" @click="copiar">Copiar</button>
      </div>
      <p class="ficha__copia" role="status">{{ mensagemCopia }}</p>

      <dl class="ficha__dados">
        <div>
          <dt>Precisão</dt>
          <dd>{{ ROTULO_PRECISAO[local.precisao] }}</dd>
        </div>
        <div>
          <dt>Fonte da localização</dt>
          <dd>
            <a :href="local.fonte.url" target="_blank" rel="noopener noreferrer">{{ local.fonte.nome }}<span class="visualmente-oculto"> (abre em nova aba)</span></a>
          </dd>
        </div>
        <div v-if="satelite">
          <dt>Imagem de satélite</dt>
          <dd v-if="dataDaImagem === 'carregando'">Consultando a data…</dd>
          <dd v-else-if="dataDaImagem">
            Capturada em {{ formatarData(dataDaImagem.data) }}<template v-if="dataDaImagem.fornecedor"> · {{ dataDaImagem.fornecedor }}</template>
          </dd>
          <dd v-else>Data não informada</dd>
        </div>
      </dl>

      <div class="ficha__links">
        <a class="ficha__link" :href="linkGoogleMaps" target="_blank" rel="noopener noreferrer">Abrir no Google Maps<span class="visualmente-oculto"> (abre em nova aba)</span></a>
        <button v-if="podeInclinar" type="button" class="ficha__link" :aria-pressed="inclinado" @click="emit('inclinar')">
          {{ inclinado ? 'Ver de cima' : 'Inclinar (3D)' }}
        </button>
        <RouterLink class="ficha__link" :to="{ name: 'projeto', params: { id: projeto.id } }">Ver projeto</RouterLink>
      </div>
    </div>
  </section>
</template>

<style scoped>
.ficha {
  display: grid;
  gap: 12px;
  min-height: 0;
  padding: 14px 16px 16px;
  overflow-y: auto;
  overscroll-behavior: contain;
  border-radius: var(--raio-g);
  background: var(--branco);
  box-shadow: 0 10px 30px rgba(20, 20, 22, 0.28);
  font-size: 14px;
}

.ficha__topo {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.ficha__identidade {
  min-width: 0;
}

.ficha__projeto {
  color: var(--tinta-suave);
  font-size: 13px;
  font-weight: 700;
}

.ficha__titulo {
  margin-top: 2px;
  font-size: 20px;
  line-height: 1.2;
}

.ficha__titulo:focus {
  outline: none;
}

.ficha__titulo:focus-visible {
  outline: 3px solid var(--laranja-forte);
}

.ficha__municipio {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 8px;
  margin-top: 3px;
  color: var(--tinta-suave);
  font-weight: 600;
}

.ficha__precisao {
  padding: 1px 8px;
  border-radius: 999px;
  background: #fff4d6;
  border: 1px solid #e3c36f;
  color: #6b4a00;
  font-size: 12px;
  font-weight: 700;
}

.ficha__fechar {
  display: grid;
  flex: none;
  place-items: center;
  width: 44px;
  height: 44px;
  margin: -8px -10px 0 0;
  border: 0;
  border-radius: 50%;
  background: none;
  color: var(--tinta-suave);
}

.ficha__fechar:hover {
  background: var(--papel-2);
  color: var(--tinta);
}

.ficha__acoes {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.ficha__acoes .botao {
  flex: 1 1 auto;
  gap: 4px;
  padding: 0 10px;
  min-height: 48px;
  font-size: 14px;
  white-space: nowrap;
}

.ficha__seta {
  transition: transform 0.2s ease;
}

.ficha__seta--aberta {
  transform: rotate(180deg);
}

.ficha__detalhes {
  display: grid;
  gap: 10px;
  padding-top: 12px;
  border-top: 1px solid var(--linha);
}

.ficha__descricao {
  line-height: 1.5;
}

.ficha__coordenadas {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 8px 8px 12px;
  border-radius: 10px;
  background: var(--papel);
}

.ficha__coordenadas p {
  display: grid;
}

.ficha__rotulo,
.ficha__dados dt {
  color: var(--tinta-suave);
  font-size: 12px;
  font-weight: 600;
}

.ficha__valor {
  font-variant-numeric: tabular-nums;
  font-weight: 700;
  font-size: 15px;
  user-select: all;
}

.ficha__copiar {
  flex: none;
  padding: 0 14px;
}

.ficha__copia {
  min-height: 0;
  color: var(--sucesso);
  font-size: 13px;
  font-weight: 600;
}

.ficha__copia:empty {
  display: none;
}

.ficha__dados {
  display: grid;
  gap: 8px;
  margin: 0;
}

.ficha__dados dd {
  margin: 0;
  font-weight: 600;
}

.ficha__links {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
}

.ficha__link {
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  padding: 0;
  border: 0;
  background: none;
  color: var(--laranja-tinta);
  font-size: 14px;
  font-weight: 700;
  text-decoration: underline;
  text-underline-offset: 3px;
}
</style>
