package dev.kaike.territorio.simulacao;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FotoDaVistoriaRepository extends JpaRepository<FotoDaVistoria, Long> {

    /** Só os metadados (sem o conteúdo), para montar o histórico sem carregar as imagens. */
    @Query("select f.id, f.vistoriaId, f.nome from FotoDaVistoria f where f.vistoriaId in :ids order by f.vistoriaId, f.ordem")
    List<Object[]> resumoPorVistoria(Collection<Long> ids);

    List<FotoDaVistoria> findByVistoriaIdIn(Collection<Long> vistoriaIds);
}
