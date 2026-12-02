package dev.kaike.territorio.simulacao;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface VistoriaRepository extends JpaRepository<Vistoria, Long> {

    /** Medição mais recente de uma etapa: o ponto de partida da próxima vistoria. */
    Optional<Vistoria> findFirstByEtapaIdOrderByRegistradaEmDescIdDesc(String etapaId);

    List<Vistoria> findByProjetoIdOrderByRegistradaEmDescIdDesc(String projetoId);

    List<Vistoria> findByProjetoIdAndInicialFalse(String projetoId);

    long countByProjetoIdAndInicialFalse(String projetoId);

    @Query("select v.projetoId, max(v.dataVistoria) from Vistoria v group by v.projetoId")
    List<Object[]> ultimaDataPorProjeto();
}
