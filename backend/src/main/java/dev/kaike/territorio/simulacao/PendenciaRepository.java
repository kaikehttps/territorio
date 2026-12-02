package dev.kaike.territorio.simulacao;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PendenciaRepository extends JpaRepository<Pendencia, Long> {

    List<Pendencia> findByProjetoIdAndSituacaoOrderByAbertaEmAscIdAsc(String projetoId, Pendencia.Situacao situacao);

    List<Pendencia> findByProjetoId(String projetoId);

    @Query("select p.projetoId, count(p), min(p.id) from Pendencia p where p.situacao = dev.kaike.territorio.simulacao.Pendencia.Situacao.ABERTA group by p.projetoId")
    List<Object[]> abertasPorProjeto();
}
