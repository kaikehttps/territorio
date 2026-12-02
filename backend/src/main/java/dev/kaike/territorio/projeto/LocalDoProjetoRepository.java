package dev.kaike.territorio.projeto;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocalDoProjetoRepository extends JpaRepository<LocalDoProjeto, Long> {

    List<LocalDoProjeto> findByProjetoIdInOrderByProjetoIdAscOrdemAsc(Collection<String> projetoIds);

    List<LocalDoProjeto> findByProjetoIdOrderByOrdemAsc(String projetoId);
}
