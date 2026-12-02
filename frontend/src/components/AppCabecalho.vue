<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import logoQuanta from '../assets/quanta-logo.png'
import { IDIOMAS, idioma, t, trocarIdioma, type Idioma } from '../i18n'
import { alternarTema, tema } from '../tema'
import BandeiraIdioma from './BandeiraIdioma.vue'

const rota = useRoute()

const menuAberto = ref(false)
const seletor = ref<HTMLElement | null>(null)
const botaoIdioma = ref<HTMLButtonElement | null>(null)
const atual = computed(() => IDIOMAS.find((i) => i.codigo === idioma.value)!)
const escuro = computed(() => tema.value === 'escuro')

async function abrirMenu(): Promise<void> {
  menuAberto.value = !menuAberto.value
  if (menuAberto.value) {
    await nextTick()
    seletor.value?.querySelector<HTMLButtonElement>('[aria-checked="true"]')?.focus()
  }
}

function escolher(codigo: Idioma): void {
  trocarIdioma(codigo)
  menuAberto.value = false
  botaoIdioma.value?.focus()
}

function fecharMenu(devolverFoco = false): void {
  if (!menuAberto.value) return
  menuAberto.value = false
  if (devolverFoco) botaoIdioma.value?.focus()
}

/** Setas para cima e para baixo percorrem os idiomas, como num menu. */
function navegar(evento: KeyboardEvent): void {
  if (evento.key !== 'ArrowDown' && evento.key !== 'ArrowUp') return
  evento.preventDefault()
  const opcoes = Array.from(seletor.value?.querySelectorAll<HTMLButtonElement>('.idiomas__opcao') ?? [])
  const indice = opcoes.indexOf(document.activeElement as HTMLButtonElement)
  const proximo = (indice + (evento.key === 'ArrowDown' ? 1 : -1) + opcoes.length) % opcoes.length
  opcoes[proximo]?.focus()
}

function cliqueFora(evento: PointerEvent): void {
  if (menuAberto.value && seletor.value && !seletor.value.contains(evento.target as Node)) fecharMenu()
}

onMounted(() => document.addEventListener('pointerdown', cliqueFora))
onBeforeUnmount(() => document.removeEventListener('pointerdown', cliqueFora))
</script>

<template>
  <header class="cabecalho">
    <div class="cabecalho__interno">
      <RouterLink to="/" class="cabecalho__marca" :aria-label="t().cabecalho.inicio">
        <img :src="logoQuanta" alt="Quanta" width="2560" height="577" class="cabecalho__logo" />
        <span class="cabecalho__divisor" aria-hidden="true"></span>
        <span class="cabecalho__nome">Território</span>
      </RouterLink>

      <div class="cabecalho__direita">
        <nav class="cabecalho__nav" :aria-label="t().cabecalho.navegacao">
          <RouterLink to="/" :class="{ ativo: rota.name === 'mapa' || rota.name === 'projeto' }">{{ t().cabecalho.projetos }}</RouterLink>
          <RouterLink to="/simular-vistoria" :class="{ ativo: rota.name === 'simular' || rota.name === 'vistoria' }">
            <span class="cabecalho__curto" aria-hidden="true">{{ t().cabecalho.vistoriaCurto }}</span><span class="cabecalho__longo">{{ t().cabecalho.simularVistoria }}</span>
          </RouterLink>
        </nav>

        <div class="cabecalho__preferencias">
          <div ref="seletor" class="idiomas" @keydown.esc="fecharMenu(true)" @keydown="navegar">
            <button
              ref="botaoIdioma"
              type="button"
              class="cabecalho__botao idiomas__botao"
              :aria-label="t().cabecalho.trocarIdioma(atual.nome)"
              aria-haspopup="true"
              :aria-expanded="menuAberto"
              aria-controls="menu-de-idiomas"
              @click="abrirMenu"
            >
              <BandeiraIdioma :idioma="atual.codigo" />
              <span class="idiomas__codigo" aria-hidden="true">{{ atual.codigo.toUpperCase() }}</span>
              <svg class="idiomas__seta" :class="{ 'idiomas__seta--aberta': menuAberto }" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6" /></svg>
            </button>

            <div v-show="menuAberto" id="menu-de-idiomas" class="idiomas__menu" role="menu" :aria-label="t().cabecalho.idioma">
              <button
                v-for="opcao in IDIOMAS"
                :key="opcao.codigo"
                type="button"
                class="idiomas__opcao"
                role="menuitemradio"
                :aria-checked="opcao.codigo === idioma"
                :lang="opcao.etiqueta"
                @click="escolher(opcao.codigo)"
              >
                <BandeiraIdioma :idioma="opcao.codigo" />
                <span>{{ opcao.nome }}</span>
                <svg v-if="opcao.codigo === idioma" class="idiomas__marca" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m5 12.5 4.5 4.5L19 7.5" /></svg>
              </button>
              <!-- No celular o tema mora aqui, para o cabeçalho caber em telas de 360 px. -->
              <button type="button" class="idiomas__opcao idiomas__tema" role="menuitemcheckbox" :aria-checked="escuro" @click="alternarTema">
                <span class="idiomas__icone-tema" aria-hidden="true">
                  <svg viewBox="0 0 24 24" width="17" height="17" fill="currentColor"><path d="M20.3 14.6A8.6 8.6 0 0 1 9.4 3.7a.6.6 0 0 0-.8-.7 9.4 9.4 0 1 0 12.4 12.4.6.6 0 0 0-.7-.8Z" /></svg>
                </span>
                <span>{{ t().cabecalho.modoEscuro }}</span>
                <span class="idiomas__chave" :class="{ 'idiomas__chave--ligada': escuro }" aria-hidden="true"></span>
              </button>
            </div>
          </div>

          <button
            type="button"
            class="cabecalho__botao tema tema--separado"
            :aria-label="escuro ? t().cabecalho.ativarClaro : t().cabecalho.ativarEscuro"
            :title="escuro ? t().cabecalho.ativarClaro : t().cabecalho.ativarEscuro"
            @click="alternarTema"
          >
            <!-- Sol no modo escuro (volta ao claro); lua no modo claro. -->
            <svg v-if="escuro" viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
              <circle cx="12" cy="12" r="4.2" fill="currentColor" stroke="none" />
              <path d="M12 2.5v2.2M12 19.3v2.2M4.6 4.6l1.6 1.6M17.8 17.8l1.6 1.6M2.5 12h2.2M19.3 12h2.2M4.6 19.4l1.6-1.6M17.8 6.2l1.6-1.6" />
            </svg>
            <svg v-else viewBox="0 0 24 24" width="19" height="19" fill="currentColor" aria-hidden="true">
              <path d="M20.3 14.6A8.6 8.6 0 0 1 9.4 3.7a.6.6 0 0 0-.8-.7 9.4 9.4 0 1 0 12.4 12.4.6.6 0 0 0-.7-.8Z" />
            </svg>
          </button>
        </div>
      </div>
    </div>
  </header>
</template>

<style scoped>
.cabecalho {
  position: sticky;
  top: 0;
  z-index: 20;
  height: var(--altura-cabecalho);
  background: var(--cabecalho);
  color: var(--branco);
}

.cabecalho__interno {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 0 var(--margem);
}

.cabecalho__marca {
  display: flex;
  flex: none;
  align-items: center;
  gap: 18px;
  color: inherit;
  text-decoration: none;
}

/* A proporção original da logo (2560 × 577) é preservada: só a altura é definida. */
.cabecalho__logo {
  height: 30px;
  width: auto;
}

.cabecalho__divisor {
  width: 1px;
  height: 28px;
  background: rgba(255, 255, 255, 0.4);
}

.cabecalho__nome {
  font-size: 19px;
  font-weight: 700;
  letter-spacing: -0.01em;
}

.cabecalho__direita {
  display: flex;
  align-items: center;
  gap: 14px;
}

.cabecalho__nav {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cabecalho__nav a {
  display: inline-flex;
  align-items: center;
  height: 40px;
  padding: 0 14px;
  border-radius: 8px;
  color: rgba(255, 255, 255, 0.88);
  font-size: 15px;
  font-weight: 600;
  text-decoration: none;
  white-space: nowrap;
  box-shadow: inset 0 -3px 0 transparent;
  transition: color 0.15s ease, box-shadow 0.15s ease, background-color 0.15s ease;
}

.cabecalho__nav a:hover {
  color: var(--branco);
  background: rgba(255, 255, 255, 0.08);
}

.cabecalho__nav a.ativo {
  color: var(--branco);
  box-shadow: inset 0 -3px 0 var(--laranja);
}

.cabecalho__curto {
  display: none;
}

.cabecalho__preferencias {
  display: flex;
  align-items: center;
  gap: 6px;
  padding-left: 14px;
  border-left: 1px solid rgba(255, 255, 255, 0.18);
}

.cabecalho__botao {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  height: 40px;
  min-width: 40px;
  padding: 0 10px;
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.06);
  color: var(--branco);
  font-size: 13.5px;
  font-weight: 700;
  transition: background-color 0.15s ease, border-color 0.15s ease;
}

.cabecalho__botao:hover {
  background: rgba(255, 255, 255, 0.14);
  border-color: rgba(255, 255, 255, 0.3);
}

.tema {
  padding: 0;
  width: 40px;
}

.idiomas {
  position: relative;
}

.idiomas__seta {
  opacity: 0.8;
  transition: transform 0.2s ease;
}

.idiomas__seta--aberta {
  transform: rotate(180deg);
}

.idiomas__menu {
  position: absolute;
  right: 0;
  top: calc(100% + 8px);
  z-index: 30;
  display: grid;
  gap: 2px;
  min-width: 220px;
  padding: 6px;
  border: 1px solid var(--linha);
  border-radius: 12px;
  background: var(--superficie);
  color: var(--tinta);
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.28);
}

.idiomas__opcao {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 44px;
  padding: 0 12px;
  border: 0;
  border-radius: 8px;
  background: none;
  font-size: 15px;
  font-weight: 600;
  text-align: left;
  white-space: nowrap;
}

.idiomas__opcao:hover,
.idiomas__opcao:focus-visible {
  background: var(--papel);
}

.idiomas__opcao[aria-checked='true'] {
  background: var(--laranja-fundo);
  font-weight: 800;
}

.idiomas__tema {
  display: none;
}

.idiomas__icone-tema {
  display: grid;
  place-items: center;
  width: 24px;
}

.idiomas__chave {
  position: relative;
  width: 36px;
  height: 20px;
  margin-left: auto;
  border-radius: 999px;
  background: var(--linha-forte);
  transition: background-color 0.2s ease;
}

.idiomas__chave::after {
  content: '';
  position: absolute;
  top: 3px;
  left: 3px;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: var(--branco);
  transition: transform 0.2s ease;
}

.idiomas__chave--ligada {
  background: var(--laranja-forte);
}

.idiomas__chave--ligada::after {
  transform: translateX(16px);
}

.idiomas__marca {
  margin-left: auto;
  color: var(--laranja-tinta);
}

.cabecalho :focus-visible {
  outline-color: #ffb27a;
}

.idiomas__menu :focus-visible {
  outline-color: var(--laranja-forte);
  outline-offset: -2px;
}

@media (max-width: 760px) {
  .cabecalho__direita {
    gap: 8px;
  }

  .cabecalho__preferencias {
    padding-left: 8px;
    gap: 4px;
  }

  .idiomas__codigo,
  .idiomas__seta {
    display: none;
  }

  .cabecalho__botao {
    width: 40px;
    padding: 0;
  }
}

@media (max-width: 600px) {
  .cabecalho__interno {
    gap: 6px;
    padding: 0 12px;
  }

  .cabecalho__marca {
    gap: 8px;
  }

  .cabecalho__logo {
    height: 17px;
  }

  .cabecalho__divisor {
    height: 18px;
  }

  .cabecalho__nome {
    font-size: 15px;
  }

  .cabecalho__direita {
    gap: 2px;
  }

  .cabecalho__nav {
    gap: 0;
  }

  .cabecalho__nav a {
    height: 44px;
    padding: 0 7px;
    font-size: 13.5px;
  }

  .cabecalho__curto {
    display: inline;
  }

  .cabecalho__longo {
    position: absolute;
    width: 1px;
    height: 1px;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
  }

  .cabecalho__preferencias {
    padding-left: 4px;
    border-left: 0;
    gap: 2px;
  }

  .tema--separado {
    display: none;
  }

  .idiomas__tema {
    display: flex;
    margin-top: 4px;
    border-top: 1px solid var(--linha);
    border-radius: 0 0 8px 8px;
    padding-top: 4px;
  }

  .cabecalho__botao {
    width: 38px;
    min-width: 38px;
    height: 40px;
    border-color: transparent;
    background: transparent;
  }
}

/* Telas estreitas: a marca fica só com a logo da Quanta. */
@media (max-width: 480px) {
  .cabecalho__divisor,
  .cabecalho__nome {
    display: none;
  }
}
</style>
