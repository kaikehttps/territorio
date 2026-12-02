import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vitest/config'

// Em desenvolvimento, /api é encaminhado para a API Spring Boot (porta 8081 por padrão).
// Em produção (Docker Compose), o nginx do contêiner "web" faz o mesmo encaminhamento.
const apiAlvo = process.env.TERRITORIO_API_URL ?? 'http://localhost:8081'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: apiAlvo, changeOrigin: true },
    },
  },
  build: {
    // O MapLibre GL é grande por natureza; separá-lo mantém o código da aplicação leve no cache.
    chunkSizeWarningLimit: 1100,
    rollupOptions: {
      output: {
        manualChunks: (id: string) => (id.includes('node_modules/maplibre-gl') ? 'maplibre' : undefined),
      },
    },
  },
  test: {
    environment: 'node',
    include: ['src/**/*.test.ts'],
  },
})
