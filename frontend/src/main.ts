import '@fontsource-variable/montserrat'
import 'maplibre-gl/dist/maplibre-gl.css'
import { createApp } from 'vue'
import App from './App.vue'
import { router } from './router'
import './styles/global.css'
// Aplicados antes de montar o app: tema sem piscar e atributo lang correto desde o início.
import './i18n'
import './tema'

createApp(App).use(router).mount('#app')
