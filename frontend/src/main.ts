import '@fontsource-variable/montserrat'
import 'maplibre-gl/dist/maplibre-gl.css'
import { createApp } from 'vue'
import App from './App.vue'
import { router } from './router'
import './styles/global.css'

createApp(App).use(router).mount('#app')
