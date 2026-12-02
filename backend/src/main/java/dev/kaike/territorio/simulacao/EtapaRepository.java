package dev.kaike.territorio.simulacao;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtapaRepository extends JpaRepository<Etapa, String> {

    List<Etapa> findByProjetoIdOrderByOrdemAsc(String projetoId);
}
