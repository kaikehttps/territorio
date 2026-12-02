package dev.kaike.territorio.simulacao;

import dev.kaike.territorio.web.RegraDeNegocioException;
import java.time.LocalDate;

/** Regras puras da medição de uma etapa. */
public final class AvancoCalculo {

    private AvancoCalculo() {
    }

    /** Diferença em pontos percentuais: negativa = abaixo do previsto, positiva = acima. */
    public static int diferencaEmPontos(int avancoMedido, int avancoPrevisto) {
        return avancoMedido - avancoPrevisto;
    }

    /** Quanto a etapa avançou desde a medição anterior, em pontos percentuais. */
    public static int evolucaoEmPontos(int avancoMedido, int avancoAnterior) {
        return avancoMedido - avancoAnterior;
    }

    /**
     * O avanço físico de uma etapa é acumulado: não pode ficar abaixo da medição anterior da mesma etapa.
     * A vistoria também não pode ser datada no futuro.
     */
    public static void validarNovaMedicao(int avancoMedido, int avancoAnterior, LocalDate dataVistoria, LocalDate hoje) {
        if (dataVistoria.isAfter(hoje)) {
            throw new RegraDeNegocioException("A data da vistoria não pode estar no futuro.");
        }
        if (avancoMedido < avancoAnterior) {
            throw new RegraDeNegocioException(
                    "O avanço acumulado (" + avancoMedido + "%) não pode ser menor que a medição anterior desta etapa (" + avancoAnterior + "%).");
        }
    }
}
