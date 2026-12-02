package dev.kaike.territorio.simulacao;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.kaike.territorio.BancoPostgresTest;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

class SimulacaoApiTest extends BancoPostgresTest {

    private static final String LINHA_LESTE = "/api/projetos/linha-leste-metro";
    private static final String MANAUS = "/api/projetos/prosamim";

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mvc;

    @BeforeEach
    void restaurarDemonstracoes() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
        mvc.perform(delete(LINHA_LESTE + "/simulacao")).andExpect(status().isNoContent());
        mvc.perform(delete(MANAUS + "/simulacao")).andExpect(status().isNoContent());
    }

    private static String hoje() {
        return LocalDate.now(ZoneId.of("America/Fortaleza")).toString();
    }

    private long pendenciaDaLinhaLeste() throws Exception {
        String json = mvc.perform(get(LINHA_LESTE + "/acompanhamento")).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.pendenciasAbertas[0].id")).longValue();
    }

    private long localDaLinhaLeste(String codigo) throws Exception {
        String json = mvc.perform(get(LINHA_LESTE)).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.<java.util.List<Object>>read(json, "$.locais[?(@.codigo == '" + codigo + "')].id").get(0)).longValue();
    }

    private ResultActions postar(String projeto, String corpo) throws Exception {
        return mvc.perform(post(projeto + "/vistorias").contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    @Test
    void linhaLesteComecaComUmaPendenciaEEtapaATrechoAEm42PorCento() throws Exception {
        mvc.perform(get(LINHA_LESTE + "/acompanhamento"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendenciasAbertas.length()").value(1))
                .andExpect(jsonPath("$.pendenciasAbertas[0].titulo").value("Trecho A · Sinalização provisória"))
                .andExpect(jsonPath("$.pendenciasAbertas[0].exemplo").value(true))
                .andExpect(jsonPath("$.pendenciasAbertas[0].local.nome").value("Estação Colégio Militar"))
                .andExpect(jsonPath("$.etapas[0].id").value("ll-trecho-a-revestimento"))
                .andExpect(jsonPath("$.etapas[0].avancoAtual").value(42))
                .andExpect(jsonPath("$.etapas[0].avancoPrevisto").value(60));

        mvc.perform(get("/api/projetos"))
                .andExpect(jsonPath("$[?(@.id == 'linha-leste-metro')].simulacao.pendenciasAbertas").value(hasItem(1)));
    }

    @Test
    void percursoDeUmMinutoResolvePendenciaEAvancaDe42Para50() throws Exception {
        long pendencia = pendenciaDaLinhaLeste();
        long colegioMilitar = localDaLinhaLeste("estacao-colegio-militar");

        String corpo = """
                {"dataVistoria": "%s", "etapaId": "ll-trecho-a-revestimento", "localId": %d, "avancoMedido": 50,
                 "observacao": "Juntas das aduelas do trecho A seladas.",
                 "pendencias": [{"pendenciaId": %d, "decisao": "RESOLVER", "nota": "Placa de acesso reposta e fixada."}]}
                """.formatted(hoje(), colegioMilitar, pendencia);

        String criada = postar(LINHA_LESTE, corpo)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.avancoAnterior").value(42))
                .andExpect(jsonPath("$.avancoMedido").value(50))
                .andExpect(jsonPath("$.evolucaoPontos").value(8))
                .andExpect(jsonPath("$.diferencaPrevisto").value(-10))
                .andExpect(jsonPath("$.local.nome").value("Estação Colégio Militar"))
                .andExpect(jsonPath("$.pendencias[0].acao").value("RESOLVIDA"))
                .andExpect(jsonPath("$.pendencias[0].titulo").value("Trecho A · Sinalização provisória"))
                .andExpect(jsonPath("$.pendencias[0].nota").value("Placa de acesso reposta e fixada."))
                .andReturn().getResponse().getContentAsString();
        long vistoriaId = ((Number) JsonPath.read(criada, "$.id")).longValue();

        // O que foi gravado reaparece igual numa nova leitura (como após recarregar a página).
        mvc.perform(get(LINHA_LESTE + "/vistorias/" + vistoriaId))
                .andExpect(jsonPath("$.evolucaoPontos").value(8))
                .andExpect(jsonPath("$.pendencias[0].acao").value("RESOLVIDA"));
        mvc.perform(get(LINHA_LESTE + "/acompanhamento"))
                .andExpect(jsonPath("$.pendenciasAbertas.length()").value(0))
                .andExpect(jsonPath("$.etapas[0].avancoAtual").value(50))
                .andExpect(jsonPath("$.historico[0].id").value(vistoriaId));
        mvc.perform(get("/api/projetos"))
                .andExpect(jsonPath("$[?(@.id == 'linha-leste-metro')].simulacao.pendenciasAbertas").value(hasItem(0)))
                .andExpect(jsonPath("$[?(@.id == 'prosamim')].simulacao.pendenciasAbertas").value(hasItem(1)));

        // A visita seguinte parte do novo estado: 50% é a nova medição anterior.
        postar(LINHA_LESTE, """
                {"dataVistoria": "%s", "etapaId": "ll-trecho-a-revestimento", "avancoMedido": 49}
                """.formatted(hoje()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(containsString("(50%)")));

        // Manaus não enxerga nada da visita de Fortaleza.
        mvc.perform(get(MANAUS + "/acompanhamento"))
                .andExpect(jsonPath("$.pendenciasAbertas.length()").value(1))
                .andExpect(jsonPath("$.historico[*].id").value(not(hasItem((int) vistoriaId))));
    }

    @Test
    void pendenciaMantidaReapareceENovaPendenciaFicaAberta() throws Exception {
        long pendencia = pendenciaDaLinhaLeste();
        postar(LINHA_LESTE, """
                {"dataVistoria": "%s", "etapaId": "ll-colegio-militar-estrutura", "avancoMedido": 40,
                 "pendencias": [{"pendenciaId": %d, "decisao": "MANTER", "nota": "Placa ainda não chegou."}],
                 "novasPendencias": [{"titulo": "Acesso norte · Iluminação do tapume"}]}
                """.formatted(hoje(), pendencia))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pendencias.length()").value(2))
                .andExpect(jsonPath("$.pendencias[0].acao").value("MANTIDA"))
                .andExpect(jsonPath("$.pendencias[1].acao").value("ABERTA"));

        mvc.perform(get(LINHA_LESTE + "/acompanhamento"))
                .andExpect(jsonPath("$.pendenciasAbertas.length()").value(2))
                .andExpect(jsonPath("$.pendenciasAbertas[*].titulo").value(hasItem("Trecho A · Sinalização provisória")))
                .andExpect(jsonPath("$.pendenciasAbertas[*].titulo").value(hasItem("Acesso norte · Iluminação do tapume")));
    }

    @Test
    void naoAceitaEtapaPendenciaOuLocalDeOutroProjeto() throws Exception {
        postar(MANAUS, """
                {"dataVistoria": "%s", "etapaId": "ll-trecho-a-revestimento", "avancoMedido": 50}
                """.formatted(hoje()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("A etapa informada não pertence a este projeto."));

        postar(MANAUS, """
                {"dataVistoria": "%s", "etapaId": "pm-paisagismo", "avancoMedido": 75,
                 "pendencias": [{"pendenciaId": %d, "decisao": "RESOLVER"}]}
                """.formatted(hoje(), pendenciaDaLinhaLeste()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("A pendência informada não pertence a este projeto."));

        postar(MANAUS, """
                {"dataVistoria": "%s", "etapaId": "pm-paisagismo", "localId": %d, "avancoMedido": 75}
                """.formatted(hoje(), localDaLinhaLeste("estacao-colegio-militar")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("O local informado não pertence a este projeto."));
    }

    @Test
    void referenciaMunicipalNaoServeComoLocalDaVistoria() throws Exception {
        String pisf = mvc.perform(get("/api/projetos/pisf")).andReturn().getResponse().getContentAsString();
        long petrolina = ((Number) JsonPath.<java.util.List<Object>>read(pisf, "$.locais[?(@.codigo == 'petrolina')].id").get(0)).longValue();

        postar("/api/projetos/pisf", """
                {"dataVistoria": "%s", "etapaId": "pisf-jati-taludes", "localId": %d, "avancoMedido": 60}
                """.formatted(hoje(), petrolina))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(containsString("referência municipal")));
    }

    @Test
    void validaFaixaDoAvancoEDataFutura() throws Exception {
        postar(LINHA_LESTE, """
                {"dataVistoria": "%s", "etapaId": "ll-trecho-a-revestimento", "avancoMedido": 120}
                """.formatted(hoje()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.avancoMedido").value("O avanço deve estar entre 0% e 100%."));

        String amanha = LocalDate.now(ZoneId.of("America/Fortaleza")).plusDays(1).toString();
        postar(LINHA_LESTE, """
                {"dataVistoria": "%s", "etapaId": "ll-trecho-a-revestimento", "avancoMedido": 50}
                """.formatted(amanha))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(containsString("futuro")));
    }

    @Test
    void restaurarAgeSoNoProjetoInformado() throws Exception {
        postar(LINHA_LESTE, """
                {"dataVistoria": "%s", "etapaId": "ll-trecho-a-revestimento", "avancoMedido": 50,
                 "pendencias": [{"pendenciaId": %d, "decisao": "RESOLVER"}]}
                """.formatted(hoje(), pendenciaDaLinhaLeste()))
                .andExpect(status().isCreated());
        postar(MANAUS, """
                {"dataVistoria": "%s", "etapaId": "pm-paisagismo", "avancoMedido": 75}
                """.formatted(hoje()))
                .andExpect(status().isCreated());

        mvc.perform(delete(LINHA_LESTE + "/simulacao")).andExpect(status().isNoContent());

        mvc.perform(get(LINHA_LESTE + "/acompanhamento"))
                .andExpect(jsonPath("$.pendenciasAbertas.length()").value(1))
                .andExpect(jsonPath("$.etapas[0].avancoAtual").value(42));
        // Manaus mantém a vistoria registrada pelo visitante.
        mvc.perform(get(MANAUS + "/acompanhamento"))
                .andExpect(jsonPath("$.etapas[0].avancoAtual").value(75));
        // A ficha documental continua intacta.
        mvc.perform(get(LINHA_LESTE)).andExpect(jsonPath("$.marco.dataRotulo").value("12/05/2025"));
    }

    // PNG 1x1 válido.
    private static final byte[] PNG = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    @Test
    void fotosSaoGravadasComAVistoriaEServidasPeloProjeto() throws Exception {
        long colegioMilitar = localDaLinhaLeste("estacao-colegio-militar");
        MockMultipartFile vistoria = new MockMultipartFile("vistoria", "", MediaType.APPLICATION_JSON_VALUE, """
                {"dataVistoria": "%s", "etapaId": "ll-colegio-militar-estrutura", "localId": %d, "avancoMedido": 41,
                 "observacao": "Fotos do acesso principal."}
                """.formatted(hoje(), colegioMilitar).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String criada = mvc.perform(multipart(LINHA_LESTE + "/vistorias")
                        .file(vistoria)
                        .file(new MockMultipartFile("fotos", "acesso.png", "image/png", PNG))
                        .file(new MockMultipartFile("fotos", "plataforma.png", "image/png", PNG)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fotos.length()").value(2))
                .andExpect(jsonPath("$.fotos[0].nome").value("acesso.png"))
                .andReturn().getResponse().getContentAsString();
        String url = JsonPath.read(criada, "$.fotos[1].url");

        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(content().bytes(PNG));
        // A foto não é servida sob outro projeto.
        mvc.perform(get(url.replace("linha-leste-metro", "prosamim"))).andExpect(status().isNotFound());

        // Restaurar a demonstração apaga as fotos do visitante junto com a vistoria.
        mvc.perform(delete(LINHA_LESTE + "/simulacao")).andExpect(status().isNoContent());
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void recusaArquivoQueNaoEImagem() throws Exception {
        MockMultipartFile vistoria = new MockMultipartFile("vistoria", "", MediaType.APPLICATION_JSON_VALUE, """
                {"dataVistoria": "%s", "etapaId": "ll-trecho-a-revestimento", "avancoMedido": 45}
                """.formatted(hoje()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(multipart(LINHA_LESTE + "/vistorias")
                        .file(vistoria)
                        .file(new MockMultipartFile("fotos", "nota.txt", "text/plain", "oi".getBytes())))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(containsString("JPEG, PNG ou WebP")));
        // Nada foi gravado: a transação inteira foi desfeita.
        mvc.perform(get(LINHA_LESTE + "/acompanhamento")).andExpect(jsonPath("$.etapas[0].avancoAtual").value(42));
    }

    @Test
    void visitaQueNaoMexeNaPendenciaAMantemAbertaEGravaEtapaELocalCertos() throws Exception {
        long nunesValente = localDaLinhaLeste("estacao-nunes-valente");
        postar(LINHA_LESTE, """
                {"dataVistoria": "%s", "etapaId": "ll-nunes-valente-escavacao", "localId": %d, "avancoMedido": 30}
                """.formatted(hoje(), nunesValente))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.etapaId").value("ll-nunes-valente-escavacao"))
                .andExpect(jsonPath("$.local.nome").value("Estação Nunes Valente (canteiro)"))
                .andExpect(jsonPath("$.avancoAnterior").value(27))
                .andExpect(jsonPath("$.pendencias.length()").value(0));
        mvc.perform(get(LINHA_LESTE + "/acompanhamento"))
                .andExpect(jsonPath("$.pendenciasAbertas.length()").value(1))
                .andExpect(jsonPath("$.pendenciasAbertas[0].titulo").value("Trecho A · Sinalização provisória"))
                .andExpect(jsonPath("$.etapas[?(@.id == 'll-trecho-a-revestimento')].avancoAtual").value(hasItem(42)))
                .andExpect(jsonPath("$.etapas[?(@.id == 'll-nunes-valente-escavacao')].avancoAtual").value(hasItem(30)));
    }

    @Test
    void projetoInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/projetos/nao-existe/acompanhamento")).andExpect(status().isNotFound());
    }
}
