package dev.kaike.territorio.projeto;

import dev.kaike.territorio.projeto.ProjetoDtos.ProjetoDetalheDto;
import dev.kaike.territorio.projeto.ProjetoDtos.ProjetoResumoDto;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projetos")
public class ProjetoController {

    private final ProjetoService servico;

    public ProjetoController(ProjetoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<ProjetoResumoDto> listar() {
        return servico.listar();
    }

    @GetMapping("/{id}")
    public ProjetoDetalheDto detalhar(@PathVariable String id) {
        return servico.detalhar(id);
    }
}
