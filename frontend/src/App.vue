<script setup lang="ts">
import AppCabecalho from './components/AppCabecalho.vue'
import AppRodape from './components/AppRodape.vue'
import { t } from './i18n'
</script>

<template>
  <a class="pular-conteudo" href="#conteudo">{{ t().comum.pularConteudo }}</a>
  <AppCabecalho />
  <main id="conteudo" tabindex="-1">
    <RouterView />
  </main>
  <AppRodape />
</template>

<style scoped>
main {
  min-height: calc(100vh - var(--altura-cabecalho) - 72px);
}

main:focus {
  outline: none;
}
</style>
