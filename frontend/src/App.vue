<script setup lang="ts">
import AppCabecalho from './components/AppCabecalho.vue'
import AppRodape from './components/AppRodape.vue'
</script>

<template>
  <a class="pular-conteudo" href="#conteudo">Pular para o conteúdo</a>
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
