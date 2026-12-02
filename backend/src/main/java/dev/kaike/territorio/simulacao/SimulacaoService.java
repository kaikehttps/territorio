package dev.kaike.territorio.simulacao;

import dev.kaike.territorio.projeto.LocalDoProjeto;
import dev.kaike.territorio.projeto.LocalDoProjetoRepository;
import dev.kaike.territorio.projeto.ProjetoDtos.ResumoSimulacaoDto;
import dev.kaike.territorio.projeto.ProjetoRepository;
import dev.kaike.territorio.simulacao.SimulacaoDtos.AcompanhamentoDto;
import dev.kaike.territorio.simulacao.SimulacaoDtos.DecisaoSobrePendencia;
import dev.kaike.territorio.simulacao.SimulacaoDtos.EtapaDto;
import dev.kaike.territorio.simulacao.SimulacaoDtos.FotoDto;
import dev.kaike.territorio.simulacao.SimulacaoDtos.LocalResumoDto;
import dev.kaike.territorio.simulacao.SimulacaoDtos.MudancaDto;
import dev.kaike.territorio.simulacao.SimulacaoDtos.NovaPendencia;
import dev.kaike.territorio.simulacao.SimulacaoDtos.NovaVistoriaRequest;
import dev.kaike.territorio.simulacao.SimulacaoDtos.PendenciaDto;
import dev.kaike.territorio.simulacao.SimulacaoDtos.VistoriaDto;
import dev.kaike.territorio.web.RecursoNaoEncontradoException;
import dev.kaike.territorio.web.RegraDeNegocioException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Simulação de vistoria por projeto. Vistorias, medições e pendências pertencem sempre ao projeto
 * do caminho da requisição; nada aqui altera as fichas documentais.
 */
@Service
public class SimulacaoService {

    /** Teto de vistorias criadas por visitantes em cada projeto, já que a demonstração é pública. */
    static final int LIMITE_DE_VISTORIAS = 50;

    private final ProjetoRepository projetos;
    private final LocalDoProjetoRepository locais;
    private final EtapaRepository etapas;
    private final VistoriaRepository vistorias;
    private final PendenciaRepository pendencias;
    private final MudancaDePendenciaRepository mudancas;
    private final FotoDaVistoriaRepository fotos;
    private final Clock relogio;

    public SimulacaoService(ProjetoRepository projetos, LocalDoProjetoRepository locais, EtapaRepository etapas,
                            VistoriaRepository vistorias, PendenciaRepository pendencias,
                            MudancaDePendenciaRepository mudancas, FotoDaVistoriaRepository fotos, Clock relogio) {
        this.projetos = projetos;
        this.locais = locais;
        this.etapas = etapas;
        this.vistorias = vistorias;
        this.pendencias = pendencias;
        this.mudancas = mudancas;
        this.fotos = fotos;
        this.relogio = relogio;
    }

    // ------------------------------------------------------------------ leitura

    /** Indicadores de cada projeto para o mapa: pendências abertas e data da última vistoria. */
    @Transactional(readOnly = true)
    public Map<String, ResumoSimulacaoDto> resumoPorProjeto() {
        Map<String, Integer> abertas = new HashMap<>();
        Map<String, Long> primeira = new HashMap<>();
        for (Object[] linha : pendencias.abertasPorProjeto()) {
            abertas.put((String) linha[0], ((Number) linha[1]).intValue());
            primeira.put((String) linha[0], ((Number) linha[2]).longValue());
        }
        Map<String, ResumoSimulacaoDto> resumo = new HashMap<>();
        for (Object[] linha : vistorias.ultimaDataPorProjeto()) {
            String projetoId = (String) linha[0];
            resumo.put(projetoId, new ResumoSimulacaoDto(abertas.getOrDefault(projetoId, 0), primeira.get(projetoId), (LocalDate) linha[1]));
        }
        abertas.forEach((projetoId, n) -> resumo.putIfAbsent(projetoId, new ResumoSimulacaoDto(n, primeira.get(projetoId), null)));
        return resumo;
    }

    @Transactional(readOnly = true)
    public AcompanhamentoDto acompanhamento(String projetoId) {
        exigirProjeto(projetoId);
        Map<Long, LocalDoProjeto> locaisDoProjeto = locaisPorId(projetoId);

        List<EtapaDto> etapasDto = etapas.findByProjetoIdOrderByOrdemAsc(projetoId).stream().map(etapa -> {
            Vistoria ultima = ultimaMedicao(etapa);
            return new EtapaDto(etapa.getId(), etapa.getNome(), resumo(locaisDoProjeto, etapa.getLocalId()),
                    etapa.getAvancoPrevisto(), ultima.getAvancoMedido(),
                    AvancoCalculo.diferencaEmPontos(ultima.getAvancoMedido(), etapa.getAvancoPrevisto()), ultima.getDataVistoria());
        }).toList();

        List<PendenciaDto> abertas = pendencias.findByProjetoIdAndSituacaoOrderByAbertaEmAscIdAsc(projetoId, Pendencia.Situacao.ABERTA)
                .stream().map(p -> paraDto(p, locaisDoProjeto)).toList();

        return new AcompanhamentoDto(projetoId, etapasDto, abertas, historico(projetoId, locaisDoProjeto));
    }

    @Transactional(readOnly = true)
    public VistoriaDto vistoria(String projetoId, long vistoriaId) {
        exigirProjeto(projetoId);
        Vistoria v = vistorias.findById(vistoriaId)
                .filter(encontrada -> encontrada.getProjetoId().equals(projetoId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Vistoria não encontrada neste projeto."));
        return montar(List.of(v), locaisPorId(projetoId)).get(0);
    }

    // ------------------------------------------------------------------ escrita

    @Transactional // chamada interna não passa pelo proxy: a transação precisa ser aberta aqui também
    public VistoriaDto registrar(String projetoId, NovaVistoriaRequest pedido) {
        return registrar(projetoId, pedido, List.of());
    }

    /** Grava a vistoria, a medição, as decisões sobre pendências e as fotos numa única transação. */
    @Transactional
    public VistoriaDto registrar(String projetoId, NovaVistoriaRequest pedido, List<FotoEnviada> fotosEnviadas) {
        exigirProjeto(projetoId);
        validarFotos(fotosEnviadas);
        if (vistorias.countByProjetoIdAndInicialFalse(projetoId) >= LIMITE_DE_VISTORIAS) {
            throw new RegraDeNegocioException("Este projeto atingiu o limite de vistorias da demonstração. Use “Restaurar demonstração”.");
        }
        Map<Long, LocalDoProjeto> locaisDoProjeto = locaisPorId(projetoId);

        Etapa etapa = etapas.findById(pedido.etapaId())
                .filter(e -> e.getProjetoId().equals(projetoId))
                .orElseThrow(() -> new RegraDeNegocioException("A etapa informada não pertence a este projeto."));
        Long localId = exigirLocalDocumentado(pedido.localId(), locaisDoProjeto);

        int anterior = ultimaMedicao(etapa).getAvancoMedido();
        AvancoCalculo.validarNovaMedicao(pedido.avancoMedido(), anterior, pedido.dataVistoria(), LocalDate.now(relogio));

        Vistoria nova = vistorias.save(new Vistoria(projetoId, localId, etapa, pedido.dataVistoria(), anterior,
                pedido.avancoMedido(), textoOuNulo(pedido.observacao()), Instant.now(relogio)));

        aplicarDecisoes(projetoId, nova, pedido.pendencias() == null ? List.of() : pedido.pendencias());
        abrirPendencias(projetoId, nova, pedido.novasPendencias() == null ? List.of() : pedido.novasPendencias(), locaisDoProjeto);
        for (int i = 0; i < fotosEnviadas.size(); i++) {
            FotoEnviada foto = fotosEnviadas.get(i);
            fotos.save(new FotoDaVistoria(nova.getId(), i + 1, foto.nome(), foto.tipo(), foto.conteudo(), Instant.now(relogio)));
        }

        return montar(List.of(nova), locaisDoProjeto).get(0);
    }

    /** Restaura só a simulação do projeto informado; fichas documentais e outros projetos ficam intactos. */
    @Transactional
    public void restaurar(String projetoId) {
        exigirProjeto(projetoId);
        List<Vistoria> dosVisitantes = vistorias.findByProjetoIdAndInicialFalse(projetoId);
        Set<Long> idsDosVisitantes = dosVisitantes.stream().map(Vistoria::getId).collect(Collectors.toSet());

        fotos.deleteAll(fotos.findByVistoriaIdIn(idsDosVisitantes));
        mudancas.deleteAll(mudancas.findByVistoriaIdInOrderByIdAsc(idsDosVisitantes));
        mudancas.flush();

        List<Pendencia> doProjeto = pendencias.findByProjetoId(projetoId);
        doProjeto.stream().filter(Pendencia::isInicial).forEach(Pendencia::reabrir);
        pendencias.deleteAll(doProjeto.stream().filter(p -> !p.isInicial()).toList());
        pendencias.flush();

        vistorias.deleteAll(dosVisitantes);
    }

    // ------------------------------------------------------------------ apoio

    private void aplicarDecisoes(String projetoId, Vistoria vistoria, List<DecisaoSobrePendencia> decisoes) {
        Set<Long> vistas = new HashSet<>();
        for (DecisaoSobrePendencia decisao : decisoes) {
            if (!vistas.add(decisao.pendenciaId())) {
                throw new RegraDeNegocioException("A mesma pendência foi avaliada mais de uma vez.");
            }
            Pendencia pendencia = pendencias.findById(decisao.pendenciaId())
                    .filter(p -> p.getProjetoId().equals(projetoId))
                    .orElseThrow(() -> new RegraDeNegocioException("A pendência informada não pertence a este projeto."));
            if (!pendencia.estaAberta()) {
                throw new RegraDeNegocioException("A pendência “" + pendencia.getTitulo() + "” já foi resolvida.");
            }
            String nota = textoOuNulo(decisao.nota());
            if (decisao.decisao() == SimulacaoDtos.Decisao.RESOLVER) {
                pendencia.resolver(vistoria.getId(), nota);
                mudancas.save(new MudancaDePendencia(vistoria.getId(), pendencia.getId(), MudancaDePendencia.Acao.RESOLVIDA, nota));
            } else {
                mudancas.save(new MudancaDePendencia(vistoria.getId(), pendencia.getId(), MudancaDePendencia.Acao.MANTIDA, nota));
            }
        }
    }

    private void abrirPendencias(String projetoId, Vistoria vistoria, List<NovaPendencia> novas, Map<Long, LocalDoProjeto> locaisDoProjeto) {
        for (NovaPendencia nova : novas) {
            Long localId = nova.localId() != null ? exigirLocalDocumentado(nova.localId(), locaisDoProjeto) : vistoria.getLocalId();
            Pendencia aberta = pendencias.save(new Pendencia(projetoId, localId, nova.titulo().strip(), textoOuNulo(nova.descricao()),
                    vistoria.getDataVistoria(), vistoria.getId()));
            mudancas.save(new MudancaDePendencia(vistoria.getId(), aberta.getId(), MudancaDePendencia.Acao.ABERTA, null));
        }
    }

    private List<VistoriaDto> historico(String projetoId, Map<Long, LocalDoProjeto> locaisDoProjeto) {
        return montar(vistorias.findByProjetoIdOrderByRegistradaEmDescIdDesc(projetoId), locaisDoProjeto);
    }

    /** Monta as vistorias com o nome da etapa e as mudanças de pendência, a partir do que está gravado. */
    private List<VistoriaDto> montar(List<Vistoria> lista, Map<Long, LocalDoProjeto> locaisDoProjeto) {
        if (lista.isEmpty()) return List.of();
        Map<String, Etapa> etapasPorId = etapas.findAllById(lista.stream().map(Vistoria::getEtapaId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Etapa::getId, Function.identity()));
        Map<Long, List<MudancaDePendencia>> mudancasPorVistoria = mudancas
                .findByVistoriaIdInOrderByIdAsc(lista.stream().map(Vistoria::getId).toList()).stream()
                .collect(Collectors.groupingBy(MudancaDePendencia::getVistoriaId));
        Map<Long, List<FotoDto>> fotosPorVistoria = new java.util.HashMap<>();
        for (Object[] linha : fotos.resumoPorVistoria(lista.stream().map(Vistoria::getId).toList())) {
            long fotoId = ((Number) linha[0]).longValue();
            long vistoriaId = ((Number) linha[1]).longValue();
            String projeto = lista.get(0).getProjetoId();
            fotosPorVistoria.computeIfAbsent(vistoriaId, k -> new java.util.ArrayList<>())
                    .add(new FotoDto(fotoId, (String) linha[2], "/api/projetos/" + projeto + "/vistorias/" + vistoriaId + "/fotos/" + fotoId));
        }
        Map<Long, String> titulos = pendencias.findAllById(mudancasPorVistoria.values().stream().flatMap(List::stream)
                        .map(MudancaDePendencia::getPendenciaId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Pendencia::getId, Pendencia::getTitulo));

        return lista.stream().map(v -> new VistoriaDto(
                v.getId(), v.getDataVistoria(), v.getRegistradaEm(), v.isInicial(), resumo(locaisDoProjeto, v.getLocalId()),
                v.getEtapaId(), etapasPorId.get(v.getEtapaId()).getNome(),
                v.getAvancoAnterior(), v.getAvancoMedido(), v.getAvancoPrevisto(),
                AvancoCalculo.evolucaoEmPontos(v.getAvancoMedido(), v.getAvancoAnterior()),
                AvancoCalculo.diferencaEmPontos(v.getAvancoMedido(), v.getAvancoPrevisto()),
                v.getObservacao(),
                mudancasPorVistoria.getOrDefault(v.getId(), List.of()).stream()
                        .map(m -> new MudancaDto(m.getPendenciaId(), titulos.get(m.getPendenciaId()), m.getAcao().name(), m.getNota()))
                        .toList(),
                fotosPorVistoria.getOrDefault(v.getId(), List.of())))
                .toList();
    }

/** Conteúdo de uma foto de vistoria, já conferida (projeto e vistoria corretos). */
    @Transactional(readOnly = true)
    public FotoDaVistoria foto(String projetoId, long vistoriaId, long fotoId) {
        vistorias.findById(vistoriaId).filter(v -> v.getProjetoId().equals(projetoId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Vistoria não encontrada neste projeto."));
        FotoDaVistoria foto = fotos.findById(fotoId).filter(f -> f.getVistoriaId().equals(vistoriaId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Foto não encontrada nesta vistoria."));
        foto.getConteudo(); // carrega o conteúdo dentro da transação
        return foto;
    }

    static final int LIMITE_DE_FOTOS = 6;
    static final int TAMANHO_MAXIMO_DA_FOTO = 3 * 1024 * 1024;
    private static final java.util.Set<String> TIPOS_DE_FOTO = java.util.Set.of("image/jpeg", "image/png", "image/webp");

    private static void validarFotos(List<FotoEnviada> enviadas) {
        if (enviadas.size() > LIMITE_DE_FOTOS) {
            throw new RegraDeNegocioException("Envie até " + LIMITE_DE_FOTOS + " fotos por vistoria.");
        }
        for (FotoEnviada foto : enviadas) {
            if (!TIPOS_DE_FOTO.contains(foto.tipo())) {
                throw new RegraDeNegocioException("A foto “" + foto.nome() + "” precisa ser JPEG, PNG ou WebP.");
            }
            if (foto.conteudo().length == 0 || foto.conteudo().length > TAMANHO_MAXIMO_DA_FOTO) {
                throw new RegraDeNegocioException("A foto “" + foto.nome() + "” deve ter até 3 MB.");
            }
        }
    }

    /** Foto recebida no envio da vistoria, independente do formato HTTP. */
    public record FotoEnviada(String nome, String tipo, byte[] conteudo) {
    }

    private Vistoria ultimaMedicao(Etapa etapa) {
        return vistorias.findFirstByEtapaIdOrderByRegistradaEmDescIdDesc(etapa.getId())
                .orElseThrow(() -> new IllegalStateException("A etapa " + etapa.getId() + " não tem medição inicial."));
    }

    /** Uma vistoria só se vincula a um ponto documentado do próprio projeto; referência municipal não basta. */
    private static Long exigirLocalDocumentado(Long localId, Map<Long, LocalDoProjeto> locaisDoProjeto) {
        if (localId == null) return null;
        LocalDoProjeto local = locaisDoProjeto.get(localId);
        if (local == null) {
            throw new RegraDeNegocioException("O local informado não pertence a este projeto.");
        }
        if (local.getPrecisao() == LocalDoProjeto.Precisao.MUNICIPAL) {
            throw new RegraDeNegocioException("“" + local.getNome() + "” é só uma referência municipal. Escolha um ponto documentado ou registre a vistoria sem local.");
        }
        return localId;
    }

    private Map<Long, LocalDoProjeto> locaisPorId(String projetoId) {
        return locais.findByProjetoIdOrderByOrdemAsc(projetoId).stream()
                .collect(Collectors.toMap(LocalDoProjeto::getId, Function.identity()));
    }

    private static LocalResumoDto resumo(Map<Long, LocalDoProjeto> locaisDoProjeto, Long localId) {
        LocalDoProjeto local = localId == null ? null : locaisDoProjeto.get(localId);
        return local == null ? null : new LocalResumoDto(local.getId(), local.getNome(), local.getPrecisao().name());
    }

    private static PendenciaDto paraDto(Pendencia p, Map<Long, LocalDoProjeto> locaisDoProjeto) {
        return new PendenciaDto(p.getId(), p.getTitulo(), p.getDescricao(), resumo(locaisDoProjeto, p.getLocalId()),
                p.getSituacao().name(), p.isInicial(), p.getAbertaEm(), p.getResolucao());
    }

    private void exigirProjeto(String projetoId) {
        if (!projetos.existsById(projetoId)) {
            throw new RecursoNaoEncontradoException("Projeto não encontrado: " + projetoId);
        }
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
