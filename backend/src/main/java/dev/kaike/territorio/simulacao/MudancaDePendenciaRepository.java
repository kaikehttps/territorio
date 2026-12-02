package dev.kaike.territorio.simulacao;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MudancaDePendenciaRepository extends JpaRepository<MudancaDePendencia, Long> {

    List<MudancaDePendencia> findByVistoriaIdInOrderByIdAsc(Collection<Long> vistoriaIds);
}
