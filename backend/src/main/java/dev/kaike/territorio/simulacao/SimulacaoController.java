package dev.kaike.territorio.simulacao;

import dev.kaike.territorio.simulacao.SimulacaoDtos.AcompanhamentoDto;
import dev.kaike.territorio.simulacao.SimulacaoDtos.NovaVistoriaRequest;
import dev.kaike.territorio.simulacao.SimulacaoDtos.VistoriaDto;
import dev.kaike.territorio.simulacao.SimulacaoService.FotoEnviada;
import jakarta.validation.Valid;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Simulação de vistoria de um projeto: tudo fica sob o identificador do projeto no caminho. */
@RestController
@RequestMapping("/api/projetos/{projetoId}")
public class SimulacaoController {

    private final SimulacaoService servico;

    public SimulacaoController(SimulacaoService servico) {
        this.servico = servico;
    }

    /** Etapas com a última medição, pendências abertas e histórico de vistorias do projeto. */
    @GetMapping("/acompanhamento")
    public AcompanhamentoDto acompanhamento(@PathVariable String projetoId) {
        return servico.acompanhamento(projetoId);
    }

    @GetMapping("/vistorias/{vistoriaId}")
    public VistoriaDto vistoria(@PathVariable String projetoId, @PathVariable long vistoriaId) {
        return servico.vistoria(projetoId, vistoriaId);
    }

    /** Vistoria sem fotos (JSON puro). */
    @PostMapping(value = "/vistorias", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VistoriaDto> registrar(@PathVariable String projetoId, @Valid @RequestBody NovaVistoriaRequest pedido) {
        return criada(projetoId, servico.registrar(projetoId, pedido));
    }

    /** Vistoria com fotos: parte "vistoria" em JSON e zero ou mais partes "fotos". */
    @PostMapping(value = "/vistorias", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VistoriaDto> registrarComFotos(
            @PathVariable String projetoId,
            @Valid @RequestPart("vistoria") NovaVistoriaRequest pedido,
            @RequestPart(value = "fotos", required = false) List<MultipartFile> fotos) {
        List<FotoEnviada> enviadas = fotos == null ? List.of() : fotos.stream()
                .filter(f -> !f.isEmpty())
                .map(SimulacaoController::lerFoto)
                .toList();
        return criada(projetoId, servico.registrar(projetoId, pedido, enviadas));
    }

    @GetMapping("/vistorias/{vistoriaId}/fotos/{fotoId}")
    public ResponseEntity<byte[]> foto(@PathVariable String projetoId, @PathVariable long vistoriaId, @PathVariable long fotoId) {
        FotoDaVistoria foto = servico.foto(projetoId, vistoriaId, fotoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.getTipo()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(foto.getConteudo());
    }

    /** Restaura a demonstração deste projeto ao cenário inicial. */
    @DeleteMapping("/simulacao")
    public ResponseEntity<Void> restaurar(@PathVariable String projetoId) {
        servico.restaurar(projetoId);
        return ResponseEntity.noContent().build();
    }

    private static ResponseEntity<VistoriaDto> criada(String projetoId, VistoriaDto criada) {
        return ResponseEntity.created(URI.create("/api/projetos/" + projetoId + "/vistorias/" + criada.id())).body(criada);
    }

    private static FotoEnviada lerFoto(MultipartFile arquivo) {
        String nome = arquivo.getOriginalFilename() == null || arquivo.getOriginalFilename().isBlank()
                ? "foto" : arquivo.getOriginalFilename();
        if (nome.length() > 160) nome = nome.substring(nome.length() - 160);
        try {
            return new FotoEnviada(nome, arquivo.getContentType() == null ? "" : arquivo.getContentType(), arquivo.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
