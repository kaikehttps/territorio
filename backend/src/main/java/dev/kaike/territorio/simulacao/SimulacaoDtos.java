package dev.kaike.territorio.simulacao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Contratos JSON da simulação de vistoria. Todos os dados aqui são de demonstração. */
public final class SimulacaoDtos {

    private SimulacaoDtos() {
    }

    // ---------- Entrada ----------

    public enum Decisao { MANTER, RESOLVER }

    /** O que a visita concluiu sobre uma pendência aberta. Itens sem decisão continuam abertos. */
    public record DecisaoSobrePendencia(
            @NotNull(message = "Informe a pendência.") Long pendenciaId,
            @NotNull(message = "Informe se a pendência continua ou foi resolvida.") Decisao decisao,
            @Size(max = 240, message = "O que foi conferido pode ter até 240 caracteres.") String nota) {
    }

    public record NovaPendencia(
            @NotBlank(message = "Dê um título à nova pendência.")
            @Size(max = 120, message = "O título pode ter até 120 caracteres.") String titulo,
            @Size(max = 300, message = "A descrição pode ter até 300 caracteres.") String descricao,
            Long localId) {
    }

    public record NovaVistoriaRequest(
            @NotNull(message = "Informe a data da vistoria.") LocalDate dataVistoria,
            @NotBlank(message = "Escolha a etapa ou o trecho.") String etapaId,
            Long localId,
            @NotNull(message = "Informe o avanço acumulado da etapa.")
            @Min(value = 0, message = "O avanço deve estar entre 0% e 100%.")
            @Max(value = 100, message = "O avanço deve estar entre 0% e 100%.") Integer avancoMedido,
            @Size(max = 500, message = "A observação pode ter até 500 caracteres.") String observacao,
            @Valid @Size(max = 20) List<DecisaoSobrePendencia> pendencias,
            @Valid @Size(max = 5, message = "Registre até 5 novas pendências por visita.") List<NovaPendencia> novasPendencias) {
    }

    // ---------- Saída ----------

    public record LocalResumoDto(long id, String nome, String precisao) {
    }

    /** Situação atual de uma etapa: a última medição é o ponto de partida da próxima vistoria. */
    public record EtapaDto(
            String id,
            String nome,
            LocalResumoDto local,
            int avancoPrevisto,
            int avancoAtual,
            int diferencaPontos,
            LocalDate ultimaMedicao) {
    }

    public record PendenciaDto(
            long id,
            String titulo,
            String descricao,
            LocalResumoDto local,
            String situacao,
            boolean exemplo,
            LocalDate abertaEm,
            String resolucao) {
    }

    public record MudancaDto(long pendenciaId, String titulo, String acao, String nota) {
    }

    public record FotoDto(long id, String nome, String url) {
    }

    /** Uma vistoria e tudo o que ela mudou: medição da etapa e pendências abertas, mantidas ou resolvidas. */
    public record VistoriaDto(
            long id,
            LocalDate dataVistoria,
            Instant registradaEm,
            boolean inicial,
            LocalResumoDto local,
            String etapaId,
            String etapaNome,
            int avancoAnterior,
            int avancoMedido,
            int avancoPrevisto,
            int evolucaoPontos,
            int diferencaPrevisto,
            String observacao,
            List<MudancaDto> pendencias,
            List<FotoDto> fotos) {
    }

    public record AcompanhamentoDto(
            String projetoId,
            List<EtapaDto> etapas,
            List<PendenciaDto> pendenciasAbertas,
            List<VistoriaDto> historico) {
    }
}
