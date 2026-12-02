package dev.kaike.territorio.projeto;

import dev.kaike.territorio.projeto.ProjetoDtos.CameraDto;
import dev.kaike.territorio.projeto.ProjetoDtos.DestaqueDto;
import dev.kaike.territorio.projeto.ProjetoDtos.FonteDto;
import dev.kaike.territorio.projeto.ProjetoDtos.FotoDto;
import dev.kaike.territorio.projeto.ProjetoDtos.LocalDto;
import dev.kaike.territorio.projeto.ProjetoDtos.MarcoDto;
import dev.kaike.territorio.projeto.ProjetoDtos.ProjetoDetalheDto;
import dev.kaike.territorio.projeto.ProjetoDtos.ProjetoResumoDto;
import dev.kaike.territorio.projeto.ProjetoDtos.ResumoSimulacaoDto;
import dev.kaike.territorio.simulacao.SimulacaoService;
import dev.kaike.territorio.web.RecursoNaoEncontradoException;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProjetoService {

    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"));

    private final ProjetoRepository projetos;
    private final FotoDocumentalRepository fotos;
    private final LocalDoProjetoRepository locais;
    private final SimulacaoService simulacao;

    public ProjetoService(ProjetoRepository projetos, FotoDocumentalRepository fotos, LocalDoProjetoRepository locais,
                          SimulacaoService simulacao) {
        this.projetos = projetos;
        this.fotos = fotos;
        this.locais = locais;
        this.simulacao = simulacao;
    }

    public List<ProjetoResumoDto> listar() {
        List<Projeto> todos = projetos.findAllByOrderByOrdemAsc();
        List<String> ids = todos.stream().map(Projeto::getId).toList();
        Map<String, List<FotoDocumental>> fotosPorProjeto = fotos.findByProjetoIdInOrderByProjetoIdAscOrdemAsc(ids).stream()
                .collect(Collectors.groupingBy(FotoDocumental::getProjetoId));
        Map<String, List<LocalDoProjeto>> locaisPorProjeto = locais.findByProjetoIdInOrderByProjetoIdAscOrdemAsc(ids).stream()
                .collect(Collectors.groupingBy(LocalDoProjeto::getProjetoId));
        Map<String, ResumoSimulacaoDto> resumoDaSimulacao = simulacao.resumoPorProjeto();

        return todos.stream()
                .map(p -> resumir(p, fotosPorProjeto.getOrDefault(p.getId(), List.of()), locaisPorProjeto.getOrDefault(p.getId(), List.of()),
                        resumoDaSimulacao.getOrDefault(p.getId(), new ResumoSimulacaoDto(0, null, null))))
                .toList();
    }

    public ProjetoDetalheDto detalhar(String id) {
        Projeto projeto = projetos.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Projeto não encontrado: " + id));
        List<FotoDto> fotosDto = fotos.findByProjetoIdOrderByOrdemAsc(id).stream().map(ProjetoService::paraDto).toList();
        List<LocalDto> locaisDto = locais.findByProjetoIdOrderByOrdemAsc(id).stream().map(ProjetoService::paraDto).toList();

        DestaqueDto destaque = projeto.getDestaqueTitulo() == null
                ? null
                : new DestaqueDto(projeto.getDestaqueTitulo(), projeto.getDestaqueTexto());

        return new ProjetoDetalheDto(
                projeto.getId(),
                projeto.getNome(),
                projeto.getMunicipio(),
                projeto.getUf(),
                projeto.getAreaAtuacao(),
                projeto.getContratante(),
                projeto.getAtuacaoQuanta(),
                destaque,
                projeto.getLatitude(),
                projeto.getLongitude(),
                rotuloDoMapa(projeto),
                camera(projeto),
                new MarcoDto(projeto.getMarcoTitulo(), projeto.getMarcoTexto(), projeto.getMarcoData(), rotuloDoMarco(projeto)),
                new FonteDto(projeto.getFonteNome(), projeto.getFonteUrl()),
                projeto.getPortfolioUrl(),
                fotosDto,
                locaisDto);
    }

    private static ProjetoResumoDto resumir(Projeto p, List<FotoDocumental> fotosDoProjeto, List<LocalDoProjeto> locaisDoProjeto,
                                            ResumoSimulacaoDto resumoDaSimulacao) {
        // A miniatura documental é a foto "depois", quando há comparação; senão, a principal.
        FotoDto miniatura = fotosDoProjeto.stream()
                .min(Comparator.comparingInt(f -> f.getPapel() == FotoDocumental.Papel.ANTES ? 1 : 0))
                .map(ProjetoService::paraDto)
                .orElse(null);
        return new ProjetoResumoDto(p.getId(), p.getNome(), p.getMunicipio(), p.getUf(), p.getAreaAtuacao(),
                p.getLatitude(), p.getLongitude(), rotuloDoMapa(p), camera(p), miniatura,
                locaisDoProjeto.stream().map(ProjetoService::paraDto).toList(), resumoDaSimulacao);
    }

    private static CameraDto camera(Projeto p) {
        return new CameraDto(p.getCameraLatitude(), p.getCameraLongitude(), p.getCameraZoom(), p.getCameraPitch(), p.getCameraBearing());
    }

    /** O rótulo do marcador é o município, salvo quando o projeto define um mais curto e preciso. */
    private static String rotuloDoMapa(Projeto p) {
        return p.getRotuloMapa() != null ? p.getRotuloMapa() : p.getMunicipio();
    }

    private static String rotuloDoMarco(Projeto p) {
        return p.getMarcoData() != null ? DATA_BR.format(p.getMarcoData()) : p.getMarcoPeriodo();
    }

    private static LocalDto paraDto(LocalDoProjeto l) {
        return new LocalDto(l.getId(), l.getCodigo(), l.getNome(), l.getDescricao(), l.getTipo(), l.getPrecisao().name(),
                l.getMunicipio(), l.getUf(), l.getLatitude(), l.getLongitude(), l.getZoom(), l.isPrincipal(),
                new FonteDto(l.getFonteNome(), l.getFonteUrl()));
    }

    private static FotoDto paraDto(FotoDocumental f) {
        // Sem reutilização confirmada, o arquivo nunca sai da API, mesmo que exista em disco.
        String arquivo = f.isReutilizacaoConfirmada() ? f.getArquivo() : null;
        return new FotoDto(f.getPapel().name(), arquivo, f.getLargura(), f.getAltura(), f.isReutilizacaoConfirmada(),
                f.isReutilizacaoConfirmada() && f.isPermiteRecorte(), f.getBaseReutilizacao(), f.getTextoAlternativo(),
                f.getLegenda(), f.getCredito(), f.getDataRegistro(), new FonteDto(f.getFonteNome(), f.getFonteUrl()));
    }
}
