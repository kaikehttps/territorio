/**
 * Data de captura da imagem de satélite num ponto, pelos metadados públicos do Esri World Imagery
 * (camadas "Resolution Metadata" do mesmo serviço usado como fundo). Independente da data do marco
 * público e da data da vistoria simulada.
 */
export interface DataDaImagem {
  /** AAAA-MM-DD */
  data: string
  fornecedor: string | null
  resolucaoMetros: number | null
}

const SERVICO = 'https://services.arcgisonline.com/arcgis/rest/services/World_Imagery/MapServer/identify'
const cache = new Map<string, Promise<DataDaImagem | null>>()

interface ResultadoIdentify {
  layerId: number
  attributes: Record<string, string | number | null>
}

/** Converte "20250919" em "2025-09-19"; qualquer outro formato é tratado como data não informada. */
export function lerDataEsri(valor: unknown): string | null {
  const texto = String(valor ?? '').trim()
  return /^\d{8}$/.test(texto) ? `${texto.slice(0, 4)}-${texto.slice(4, 6)}-${texto.slice(6, 8)}` : null
}

export function consultarDataDaImagem(latitude: number, longitude: number): Promise<DataDaImagem | null> {
  const chave = `${latitude.toFixed(4)},${longitude.toFixed(4)}`
  const emCache = cache.get(chave)
  if (emCache) return emCache

  const parametros = new URLSearchParams({
    geometry: `${longitude},${latitude}`,
    geometryType: 'esriGeometryPoint',
    sr: '4326',
    layers: 'all',
    tolerance: '0',
    mapExtent: '-180,-85,180,85',
    imageDisplay: '1000,1000,96',
    returnGeometry: 'false',
    f: 'json',
  })

  const consulta = fetch(`${SERVICO}?${parametros}`)
    .then((r) => (r.ok ? r.json() : null))
    .then((json: { results?: ResultadoIdentify[] } | null) => {
      // As camadas 5 em diante são metadados por resolução; a de menor número é a mais detalhada.
      const resultado = (json?.results ?? [])
        .filter((r) => r.layerId >= 5 && lerDataEsri(r.attributes.SRC_DATE))
        .sort((a, b) => a.layerId - b.layerId)[0]
      if (!resultado) return null
      const a = resultado.attributes
      return {
        data: lerDataEsri(a.SRC_DATE)!,
        fornecedor: typeof a.NICE_DESC === 'string' && a.NICE_DESC ? a.NICE_DESC : null,
        resolucaoMetros: typeof a.SRC_RES === 'number' ? a.SRC_RES : Number(a.SRC_RES) || null,
      }
    })
    .catch(() => null)

  cache.set(chave, consulta)
  return consulta
}
