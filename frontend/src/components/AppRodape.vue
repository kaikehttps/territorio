<script setup lang="ts">
import { t } from '../i18n'
</script>

<template>
  <footer class="rodape">
    <p>{{ t().comum.rodape }}</p>
  </footer>
</template>

<style scoped>
.rodape {
  margin: 0 var(--margem);
  padding: 22px 0 26px;
  border-top: 1px solid var(--linha-forte);
  color: var(--tinta-suave);
  font-size: 13px;
}
</style>
