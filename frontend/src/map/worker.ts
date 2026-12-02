import { setWorkerUrl } from 'maplibre-gl'
// O worker do MapLibre GL 6 é um arquivo autocontido. Por padrão ele é procurado ao lado do módulo principal,
// o que deixa de valer quando o Vite junta tudo em chunks; importá-lo como asset garante o caminho certo
// tanto no servidor de desenvolvimento quanto no build.
import urlDoWorker from 'maplibre-gl/dist/maplibre-gl-worker.mjs?url'

setWorkerUrl(urlDoWorker)
