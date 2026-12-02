/** Fotos da vistoria: reduzidas no navegador antes do envio, para caber no limite da API (3 MB cada). */

export const LIMITE_DE_FOTOS = 6
const LADO_MAXIMO = 1600

export interface FotoPreparada {
  chave: string
  nome: string
  arquivo: Blob
  previa: string
}

/** Reduz a foto para no máximo 1600 px no lado maior, em JPEG. Se o navegador não conseguir, envia o original. */
export async function prepararFoto(original: File): Promise<FotoPreparada> {
  const nome = original.name.replace(/\.[^.]+$/, '') + '.jpg'
  let arquivo: Blob = original
  try {
    const imagem = await createImageBitmap(original)
    const escala = Math.min(1, LADO_MAXIMO / Math.max(imagem.width, imagem.height))
    const tela = document.createElement('canvas')
    tela.width = Math.round(imagem.width * escala)
    tela.height = Math.round(imagem.height * escala)
    tela.getContext('2d')!.drawImage(imagem, 0, 0, tela.width, tela.height)
    imagem.close()
    const reduzida = await new Promise<Blob | null>((ok) => tela.toBlob(ok, 'image/jpeg', 0.82))
    if (reduzida) arquivo = reduzida
  } catch {
    // Formato que o navegador não decodifica: a API recusa se não for JPEG, PNG ou WebP.
  }
  return { chave: `${Date.now()}-${Math.random().toString(36).slice(2)}`, nome: arquivo === original ? original.name : nome, arquivo, previa: URL.createObjectURL(arquivo) }
}
