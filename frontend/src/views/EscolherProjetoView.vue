<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { api, ErroDeApi, SELO_SIMULACAO } from '../api/cliente'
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
    erro.value = e instanceof ErroDeApi ? e.message : 'Não foi possível carregar os projetos.'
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
      <h1>Nova vistoria</h1>
      <span class="selo" :title="SELO_SIMULACAO">Simulação<span class="visualmente-oculto"> · {{ SELO_SIMULACAO }}</span></span>
    </div>

    <p v-if="erro" class="escolher__erro" role="alert">{{ erro }}</p>

    <form class="escolher__form" novalidate @submit.prevent="continuar">
      <div class="campo">
        <label for="escolher-projeto">Projeto</label>
        <select id="escolher-projeto" v-model="projetoId" :aria-invalid="tentou && !projeto">
          <option value="" disabled>Selecione o projeto</option>
          <option v-for="p in projetos" :key="p.id" :value="p.id">{{ p.nome }} · {{ p.municipio }}, {{ p.uf }}</option>
        </select>
        <p v-if="tentou && !projeto" class="campo__erro">Selecione o projeto.</p>
      </div>

      <div class="campo">
        <label for="escolher-local">Local</label>
        <select id="escolher-local" v-model="localId" :disabled="!projeto" :aria-invalid="tentou && !!projeto && localId === null">
          <option :value="null" disabled>{{ projeto ? 'Selecione o local' : 'Escolha antes o projeto' }}</option>
          <option v-for="l in locais" :key="l.id" :value="l.id">{{ l.nome }}{{ l.precisao === 'APROXIMADA' ? ' (aproximado)' : '' }}</option>
        </select>
        <p v-if="tentou && projeto && localId === null" class="campo__erro">Selecione o local.</p>
      </div>

      <button type="submit" class="botao botao--primario">Continuar</button>
    </form>

    <p class="escolher__mapa">Prefere achar no mapa? <RouterLink to="/">Abrir o mapa de projetos</RouterLink></p>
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
  background: var(--grafite-900);
  color: var(--branco);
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
  background: var(--branco);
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
