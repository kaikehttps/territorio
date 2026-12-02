<script setup lang="ts">
import { useRoute } from 'vue-router'
import logoQuanta from '../assets/quanta-logo.png'

const rota = useRoute()
</script>

<template>
  <header class="cabecalho">
    <div class="cabecalho__interno">
      <RouterLink to="/" class="cabecalho__marca" aria-label="Território, página inicial">
        <img :src="logoQuanta" alt="Quanta" width="2560" height="577" class="cabecalho__logo" />
        <span class="cabecalho__divisor" aria-hidden="true"></span>
        <span class="cabecalho__nome">Território</span>
      </RouterLink>

      <nav class="cabecalho__nav" aria-label="Principal">
        <RouterLink to="/" :class="{ ativo: rota.name === 'mapa' || rota.name === 'projeto' }">Projetos</RouterLink>
        <RouterLink to="/simular-vistoria" :class="{ ativo: rota.name === 'simular' || rota.name === 'vistoria' }">
          <span class="cabecalho__curto" aria-hidden="true">Vistoria</span><span class="cabecalho__longo">Simular vistoria</span>
        </RouterLink>
      </nav>
    </div>
  </header>
</template>

<style scoped>
.cabecalho {
  position: sticky;
  top: 0;
  z-index: 20;
  height: var(--altura-cabecalho);
  background: var(--grafite-900);
  color: var(--branco);
}

.cabecalho__interno {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--margem);
}

.cabecalho__marca {
  display: flex;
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

@media (max-width: 600px) {
  .cabecalho__marca {
    gap: 10px;
  }

  .cabecalho__logo {
    height: 19px;
  }

  .cabecalho__divisor {
    height: 20px;
  }

  .cabecalho__nome {
    font-size: 16px;
  }

  .cabecalho__nav {
    gap: 2px;
  }

  .cabecalho__nav a {
    height: 44px;
    padding: 0 9px;
    font-size: 14px;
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
}

.cabecalho :focus-visible {
  outline-color: #ffb27a;
}
</style>
