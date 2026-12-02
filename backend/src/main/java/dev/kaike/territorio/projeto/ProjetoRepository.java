package dev.kaike.territorio.projeto;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjetoRepository extends JpaRepository<Projeto, String> {

    List<Projeto> findAllByOrderByOrdemAsc();
}
