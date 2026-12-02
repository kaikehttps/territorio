<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { api, ErroDeApi } from '../api/cliente'
import { t } from '../i18n'
import type { ProjetoResumo } from '../api/tipos'
import { mapaStore } from '../stores/mapaStore'

/** Entrada direta em "Simular vistoria" sem contexto: o visitante escolhe o projeto e o local. */
const router = useRouter()
const projetos = ref<ProjetoResumo[]>([])
const erro = ref<string | null>(null)
const projetoId = ref('')
const localId = ref<number | null>(null)
const tentou = ref(false)

const projeto = computed(() => projetos.value.find((p) => p.id === projetoId.value) ?? null)
const locais = computed(() => projeto.value?.locais.filter((l) => l.precisao !== 'MUNICIPAL') ?? [])

watch(projetoId, () => {
  localId.value = locais.value.length === 1 ? locais.value[0]!.id : null
})

onMounted(async () => {
  try {
    projetos.value = await api.listarProjetos()
    // Projeto já escolhido no mapa (sem local): vem preenchido.
    if (mapaStore.escolhidoPeloVisitante && mapaStore.selecionadoId) projetoId.value = mapaStore.selecionadoId
  } catch (e) {
    erro.value = e instanceof ErroDeApi ? e.message : t().mapa.erroProjetos
  }
})

function continuar(): void {
  tentou.value = true
  if (!projeto.value || localId.value === null) return
  void router.push({ name: 'vistoria', params: { id: projeto.value.id }, query: { local: String(localId.value) } })
}
</script>

<template>
  <div class="escolher">
    <div class="escolher__titulo">
      <h1>{{ t().vistoria.titulo }}</h1>
      <span class="selo" :title="t().comum.selo">{{ t().vistoria.selo }}<span class="visualmente-oculto"> · {{ t().comum.selo }}</span></span>
    </div>

    <p v-if="erro" class="escolher__erro" role="alert">{{ erro }}</p>

    <form class="escolher__form" novalidate @submit.prevent="continuar">
      <div class="campo">
        <label for="escolher-projeto">{{ t().escolher.projeto }}</label>
        <select id="escolher-projeto" v-model="projetoId" :aria-invalid="tentou && !projeto">
          <option value="" disabled>{{ t().escolher.selecioneProjeto }}</option>
          <option v-for="p in projetos" :key="p.id" :value="p.id">{{ p.nome }} · {{ p.municipio }}, {{ p.uf }}</option>
        </select>
        <p v-if="tentou && !projeto" class="campo__erro">{{ t().escolher.erroProjeto }}</p>
      </div>

      <div class="campo">
        <label for="escolher-local">{{ t().vistoria.local }}</label>
        <select id="escolher-local" v-model="localId" :disabled="!projeto" :aria-invalid="tentou && !!projeto && localId === null">
          <option :value="null" disabled>{{ projeto ? t().vistoria.selecioneLocal : t().escolher.escolhaAntes }}</option>
          <option v-for="l in locais" :key="l.id" :value="l.id">{{ l.nome }}{{ l.precisao === 'APROXIMADA' ? ` ${t().vistoria.aproximado}` : '' }}</option>
        </select>
        <p v-if="tentou && projeto && localId === null" class="campo__erro">{{ t().escolher.erroLocal }}</p>
      </div>

      <button type="submit" class="botao botao--primario">{{ t().escolher.continuar }}</button>
    </form>

    <p class="escolher__mapa">{{ t().escolher.prefereMapa }} <RouterLink to="/">{{ t().escolher.abrirMapa }}</RouterLink></p>
  </div>
</template>

<style scoped>
.escolher {
  display: grid;
  gap: 20px;
  max-width: 640px;
  margin: 0 auto;
  padding: 24px var(--margem) 40px;
}

.escolher__titulo {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.escolher__titulo h1 {
  font-size: 28px;
}

.selo {
  padding: 3px 10px;
  border-radius: 999px;
  background: var(--destaque-fundo);
  color: var(--destaque-texto);
  font-size: 12.5px;
  font-weight: 700;
}

.escolher__erro {
  color: var(--alerta-tinta);
  font-weight: 700;
}

.escolher__form {
  display: grid;
  gap: 20px;
}

.campo {
  display: grid;
  gap: 6px;
}

.campo label {
  font-weight: 700;
}

.campo select {
  width: 100%;
  min-height: 48px;
  padding: 10px 12px;
  border: 1.5px solid var(--linha-forte);
  border-radius: 10px;
  background: var(--superficie);
  font-size: 16px;
}

.campo select:disabled {
  background: var(--papel-2);
  color: var(--tinta-suave);
}

.campo [aria-invalid='true'] {
  border-color: var(--alerta);
}

.campo__erro {
  color: var(--alerta-tinta);
  font-size: 14px;
  font-weight: 700;
}

.escolher__form .botao {
  min-height: 52px;
}

.escolher__mapa {
  color: var(--tinta-suave);
  font-weight: 600;
}
</style>
