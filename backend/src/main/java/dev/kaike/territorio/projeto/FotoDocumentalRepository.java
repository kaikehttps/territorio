package dev.kaike.territorio.projeto;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FotoDocumentalRepository extends JpaRepository<FotoDocumental, Long> {

    List<FotoDocumental> findByProjetoIdInOrderByProjetoIdAscOrdemAsc(Collection<String> projetoIds);

    List<FotoDocumental> findByProjetoIdOrderByOrdemAsc(String projetoId);
}
