package dev.kaike.territorio.simulacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.kaike.territorio.web.RegraDeNegocioException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class AvancoCalculoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 2);

    @Test
    void medicaoDeCinquentaParaPrevistoDeSessentaFicaDezPontosAbaixo() {
        assertThat(AvancoCalculo.diferencaEmPontos(50, 60)).isEqualTo(-10);
    }

    @Test
    void medicaoAcimaDoPrevistoTemDiferencaPositiva() {
        assertThat(AvancoCalculo.diferencaEmPontos(65, 60)).isEqualTo(5);
    }

    @Test
    void medicaoIgualAoPrevistoTemDiferencaZero() {
        assertThat(AvancoCalculo.diferencaEmPontos(60, 60)).isZero();
    }

    @Test
    void aceitaMedicaoIgualOuMaiorQueAAnterior() {
        assertThatCode(() -> AvancoCalculo.validarNovaMedicao(42, 42, HOJE, HOJE)).doesNotThrowAnyException();
        assertThatCode(() -> AvancoCalculo.validarNovaMedicao(50, 42, HOJE.minusDays(1), HOJE)).doesNotThrowAnyException();
    }

    @Test
    void recusaMedicaoMenorQueAAnterior() {
        assertThatThrownBy(() -> AvancoCalculo.validarNovaMedicao(40, 42, HOJE, HOJE))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("40%")
                .hasMessageContaining("42%");
    }

    @Test
    void recusaDataNoFuturo() {
        assertThatThrownBy(() -> AvancoCalculo.validarNovaMedicao(50, 42, HOJE.plusDays(1), HOJE))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("futuro");
    }
}
