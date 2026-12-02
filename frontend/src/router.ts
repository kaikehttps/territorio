import { createRouter, createWebHistory } from 'vue-router'
import { t } from './i18n'
import { mapaStore } from './stores/mapaStore'

const NOME_DO_SITE = 'Território · Quanta'

declare module 'vue-router' {
  interface RouteMeta {
    /** Chave do título em t().titulos; as telas que carregam dados refinam o título depois. */
    titulo?: 'projetos' | 'ficha' | 'vistoria' | 'simular'
  }
}

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'mapa',
      component: () => import('./views/MapaProjetosView.vue'),
      meta: { titulo: 'projetos' },
    },
    {
      path: '/projetos/:id',
      name: 'projeto',
      component: () => import('./views/ProjetoFichaView.vue'),
      props: true,
      meta: { titulo: 'ficha' },
    },
    {
      // Rota específica por projeto: recarregar ou abrir o link preserva o contexto da vistoria.
      path: '/projetos/:id/vistoria',
      name: 'vistoria',
      component: () => import('./views/VistoriaView.vue'),
      props: true,
      meta: { titulo: 'vistoria' },
    },
    {
      // Atalho do cabeçalho: com projeto e local escolhidos no mapa, abre a vistoria deles; senão, pede os dois.
      path: '/simular-vistoria',
      name: 'simular',
      component: () => import('./views/EscolherProjetoView.vue'),
      meta: { titulo: 'simular' },
      beforeEnter: () => {
        if (!mapaStore.escolhidoPeloVisitante || !mapaStore.selecionadoId || mapaStore.localAtivoId === null) return true
        return { name: 'vistoria', params: { id: mapaStore.selecionadoId }, query: { local: String(mapaStore.localAtivoId) } }
      },
    },
    { path: '/:resto(.*)*', redirect: '/' },
  ],
  scrollBehavior: (para, _de, salvo) => {
    if (salvo) return salvo
    if (para.hash) return { el: para.hash, top: 72 }
    return { top: 0 }
  },
})

router.afterEach((para) => {
  // As telas que carregam dados refinam o título depois (ex.: nome do projeto).
  document.title = para.meta.titulo ? `${t().titulos[para.meta.titulo]} · ${NOME_DO_SITE}` : NOME_DO_SITE
})
