package dev.kaike.territorio.projeto;

import java.time.LocalDate;
import java.util.List;

/** Contratos JSON da API de projetos. */
public final class ProjetoDtos {

    private ProjetoDtos() {
    }

    public record CameraDto(double latitude, double longitude, double zoom, double pitch, double bearing) {
    }

    public record FonteDto(String nome, String url) {
    }

    public record DestaqueDto(String titulo, String texto) {
    }

    /** {@code dataRotulo} traz a data da fonte já formatada (ex.: "12/05/2025" ou "julho de 2025"). */
    public record MarcoDto(String titulo, String texto, LocalDate data, String dataRotulo) {
    }

    /** Local documentado do projeto, com a fonte da posição e a precisão que ela permite. */
    public record LocalDto(
            long id,
            String codigo,
            String nome,
            String descricao,
            String tipo,
            String precisao,
            String municipio,
            String uf,
            double latitude,
            double longitude,
            double zoom,
            boolean principal,
            FonteDto fonte) {
    }

    /** Indicadores da simulação exibidos no mapa (sempre identificados como dados de demonstração). */
    public record ResumoSimulacaoDto(int pendenciasAbertas, Long primeiraPendenciaAberta, LocalDate ultimaVistoria) {
    }

    public record FotoDto(
            String papel,
            String arquivo,
            Integer largura,
            Integer altura,
            boolean reutilizacaoConfirmada,
            boolean permiteRecorte,
            String baseReutilizacao,
            String textoAlternativo,
            String legenda,
            String credito,
            LocalDate dataRegistro,
            FonteDto fonte) {
    }

    public record ProjetoResumoDto(
            String id,
            String nome,
            String municipio,
            String uf,
            String areaAtuacao,
            double latitude,
            double longitude,
            String rotuloMapa,
            CameraDto camera,
            FotoDto miniatura,
            List<LocalDto> locais,
            ResumoSimulacaoDto simulacao) {
    }

    public record ProjetoDetalheDto(
            String id,
            String nome,
            String municipio,
            String uf,
            String areaAtuacao,
            String contratante,
            String atuacaoQuanta,
            DestaqueDto destaque,
            double latitude,
            double longitude,
            String rotuloMapa,
            CameraDto camera,
            MarcoDto marco,
            FonteDto fonte,
            String portfolioUrl,
            List<FotoDto> fotos,
            List<LocalDto> locais) {
    }
}
