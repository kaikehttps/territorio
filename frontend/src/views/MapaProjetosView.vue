<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { api, ErroDeApi } from '../api/cliente'
import type { ProjetoResumo } from '../api/tipos'
import MapaCartografico from '../components/MapaCartografico.vue'
import ProjetoCard from '../components/ProjetoCard.vue'
import { idioma, t } from '../i18n'
import { mapaStore } from '../stores/mapaStore'

const projetos = ref<ProjetoResumo[]>([])
const carregando = ref(true)
const erro = ref<string | null>(null)
const mapa = ref<InstanceType<typeof MapaCartografico> | null>(null)
const lateral = ref<HTMLElement | null>(null)

/** No celular, a lista é uma folha recolhível sobre o mapa; no computador, uma coluna ao lado. */
const consulta = window.matchMedia('(max-width: 899px)')
const ehCelular = ref(consulta.matches)
const listaAberta = ref(false)
const alturaDaLista = ref(0)

const noBrasil = computed(() => mapaStore.escopo === 'br')
const titulo = computed(() => (noBrasil.value ? t().mapa.tituloBrasil : t().mapa.tituloCeara))
const visiveis = computed(() => (noBrasil.value ? projetos.value : projetos.value.filter((p) => p.uf === 'CE')))
const haPendencias = computed(() => visiveis.value.some((p) => p.simulacao.pendenciasAbertas > 0))
const fichaAberta = computed(() => mapaStore.painelAberto && mapaStore.localAtivoId !== null)
/** No celular, a ficha do local ocupa o lugar da lista. */
const listaOculta = computed(() => ehCelular.value && fichaAberta.value)
const obstrucao = computed(() => (ehCelular.value && !listaOculta.value ? alturaDaLista.value : 0))

async function carregar(): Promise<void> {
  carregando.value = true
  erro.value = null
  try {
    projetos.value = await api.listarProjetos()
  } catch (e) {
    erro.value = e instanceof ErroDeApi ? e.message : t().mapa.erroProjetos
  } finally {
    carregando.value = false
  }
}

/** Cartão, rótulo e marcador usam o mesmo caminho de seleção. */
function selecionar(id: string): void {
  mapa.value?.selecionarProjeto(id)
}

function selecionarLocal(projetoId: string, localId: number): void {
  // No celular, a lista recolhe para o ponto e a ficha ficarem à vista.
  listaAberta.value = false
  mapa.value?.selecionarLocal(localId, projetoId)
}

async function verTodosNoBrasil(): Promise<void> {
  mapaStore.escopo = 'br'
  listaAberta.value = false
  await nextTick()
  mapa.value?.enquadrarEscopo()
}

async function voltarAoCeara(): Promise<void> {
  mapaStore.escopo = 'ce'
  listaAberta.value = false
  const selecionado = projetos.value.find((p) => p.id === mapaStore.selecionadoId)
  if (!selecionado || selecionado.uf !== 'CE') {
    mapaStore.selecionadoId = projetos.value.find((p) => p.uf === 'CE')?.id ?? null
    mapaStore.localAtivoId = null
  }
  await nextTick()
  mapa.value?.enquadrarEscopo()
}

function aoMudarTela(e: MediaQueryListEvent): void {
  ehCelular.value = e.matches
}

let observador: ResizeObserver | null = null
watch(lateral, (elemento) => {
  observador?.disconnect()
  if (!elemento) return
  observador = new ResizeObserver(() => (alturaDaLista.value = elemento.offsetHeight))
  observador.observe(elemento)
})

onMounted(() => {
  consulta.addEventListener('change', aoMudarTela)
  void carregar()
})
onBeforeUnmount(() => {
  consulta.removeEventListener('change', aoMudarTela)
  observador?.disconnect()
})
</script>

<template>
  <div class="pagina">
    <div v-if="erro" class="estado" role="alert">
      <p>{{ erro }}</p>
      <button type="button" class="botao botao--primario" @click="carregar">{{ t().comum.tentarNovamente }}</button>
    </div>

    <div v-else class="grade" :style="{ '--folga-dos-controles': `${obstrucao}px` }">
      <div class="grade__mapa">
        <!-- Trocar o idioma recria o mapa (os controles do MapLibre recebem os textos na criação); a câmera é preservada. -->
        <MapaCartografico
          v-if="!carregando"
          :key="idioma"
          ref="mapa"
          :projetos="projetos"
          :escopo="mapaStore.escopo"
          :obstrucao-inferior="obstrucao"
        />
      </div>

      <section
        v-show="!listaOculta"
        ref="lateral"
        class="lateral"
        :class="{ 'lateral--aberta': listaAberta }"
        aria-labelledby="titulo-lista"
      >
        <div class="lateral__topo">
          <div class="lateral__titulo">
            <h1 id="titulo-lista">{{ titulo }}</h1>
            <p class="lateral__contagem">{{ t().mapa.contagem(visiveis.length) }}</p>
          </div>
          <button
            type="button"
            class="lateral__alca"
            :aria-expanded="listaAberta"
            aria-controls="lista-de-projetos"
            @click="listaAberta = !listaAberta"
          >
            {{ listaAberta ? t().mapa.ocultarLista : t().mapa.verLista }}
            <svg :class="{ girada: listaAberta }" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 15 6-6 6 6" /></svg>
          </button>
        </div>

        <div id="lista-de-projetos" class="lateral__corpo">
          <p v-if="carregando" class="lateral__vazio">{{ t().mapa.carregandoProjetos }}</p>
          <ul v-else class="lateral__lista">
            <ProjetoCard
              v-for="projeto in visiveis"
              :key="projeto.id"
              :projeto="projeto"
              :selecionado="projeto.id === mapaStore.selecionadoId"
              :local-ativo-id="projeto.id === mapaStore.selecionadoId ? mapaStore.localAtivoId : null"
              @selecionar="selecionar(projeto.id)"
              @selecionar-local="selecionarLocal(projeto.id, $event)"
            />
          </ul>

          <div class="lateral__rodape">
            <button v-if="!noBrasil" type="button" class="botao botao--contorno" @click="verTodosNoBrasil">{{ t().mapa.verTodosNoBrasil }}</button>
            <button v-else type="button" class="botao botao--contorno" @click="voltarAoCeara">{{ t().mapa.voltarAoCeara }}</button>
            <p v-if="haPendencias" class="lateral__legenda">
              <span class="lateral__selo" aria-hidden="true">1</span>
              {{ t().mapa.legendaPendencias }} · {{ t().comum.selo }}
            </p>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.pagina {
  max-width: var(--largura-max);
  margin: 0 auto;
  padding: 20px var(--margem) 16px;
}

.grade {
  display: grid;
  grid-template-columns: minmax(0, 7fr) minmax(300px, 3fr);
  gap: 20px;
  height: clamp(520px, calc(100vh - var(--altura-cabecalho) - 40px), 900px);
}

.grade__mapa {
  min-width: 0;
  min-height: 0;
}

.lateral {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;
  min-height: 0;
}

.lateral__topo {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
}

.lateral__titulo h1 {
  font-size: 24px;
}

.lateral__contagem {
  margin-top: 2px;
  color: var(--tinta-suave);
  font-size: 13.5px;
  font-weight: 600;
}

.lateral__alca {
  display: none;
}

.lateral__corpo {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 0;
  flex: 1;
}

.lateral__lista {
  display: grid;
  align-content: start;
  gap: 8px;
  margin: 0;
  padding: 2px;
  overflow-y: auto;
}

.lateral__vazio {
  color: var(--tinta-suave);
}

.lateral__rodape {
  display: grid;
  gap: 10px;
  justify-items: start;
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px solid var(--linha);
}

.lateral__legenda {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--tinta-suave);
  font-size: 12.5px;
  font-weight: 600;
}

.lateral__selo {
  display: grid;
  place-items: center;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: var(--alerta);
  color: var(--branco);
  font-size: 11px;
  font-weight: 800;
}

.estado {
  display: grid;
  gap: 16px;
  justify-items: start;
  margin-top: 28px;
  padding: 28px;
  border: 1px solid var(--laranja-borda);
  border-radius: var(--raio);
  background: var(--laranja-fundo);
  font-weight: 600;
}

/* ---------- Celular: mapa em tela cheia e lista como folha inferior ---------- */
@media (max-width: 899px) {
  .pagina {
    padding: 0;
  }

  .grade {
    position: relative;
    display: block;
    height: calc(100dvh - var(--altura-cabecalho));
    min-height: 480px;
  }

  .grade__mapa {
    position: absolute;
    inset: 0;
  }

  .lateral {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 4;
    gap: 0;
    max-height: 58%;
    padding: 6px 16px calc(10px + env(safe-area-inset-bottom));
    border-radius: 18px 18px 0 0;
    background: var(--superficie);
    box-shadow: 0 -8px 24px rgba(20, 20, 22, 0.22);
  }

  .lateral__topo {
    align-items: center;
    min-height: 52px;
  }

  .lateral__titulo h1 {
    font-size: 18px;
  }

  .lateral__contagem {
    font-size: 12.5px;
  }

  .lateral__alca {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-height: 44px;
    padding: 0 14px;
    border: 1.5px solid var(--linha-forte);
    border-radius: 999px;
    background: var(--superficie);
    font-size: 14px;
    font-weight: 700;
  }

  .lateral__alca svg {
    transition: transform 0.2s ease;
  }

  .lateral__alca svg.girada {
    transform: rotate(180deg);
  }

  .lateral__corpo {
    display: none;
  }

  .lateral--aberta .lateral__corpo {
    display: flex;
    padding-top: 8px;
  }

  .lateral__rodape {
    margin-top: 0;
  }
}
</style>
