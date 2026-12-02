package dev.kaike.territorio.projeto;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.kaike.territorio.BancoPostgresTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

class ProjetoApiTest extends BancoPostgresTest {

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mvc;

    @BeforeEach
    void configurar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
    }

    @Test
    void listaOsCincoProjetosDeBenthamObras() throws Exception {
        mvc.perform(get("/api/projetos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].id").value("linha-leste-metro"))
                .andExpect(jsonPath("$[0].municipio").value("Fortaleza"))
                .andExpect(jsonPath("$[0].uf").value("CE"))
                .andExpect(jsonPath("$[0].areaAtuacao").value("Supervisão de obras"))
                .andExpect(jsonPath("$[1].id").value("joao-pessoa-sustentavel"))
                .andExpect(jsonPath("$[2].id").value("prosamim"))
                .andExpect(jsonPath("$[3].id").value("polos-regionais-ceara"))
                .andExpect(jsonPath("$[4].id").value("pisf"))
                // Sem rótulo próprio, o marcador usa o município.
                .andExpect(jsonPath("$[0].rotuloMapa").value("Fortaleza"))
                // A miniatura de Manaus é a foto "depois" (confirmada); as demais não têm arquivo publicado.
                .andExpect(jsonPath("$[2].miniatura.papel").value("DEPOIS"))
                .andExpect(jsonPath("$[2].miniatura.arquivo").value("/media/manaus-largo-mestre-chico-depois.png"))
                .andExpect(jsonPath("$[0].miniatura.arquivo").doesNotExist());
    }

    @Test
    void polosRegionaisTemMarcoDatadoLocalizacaoEFotoSemReutilizacaoConfirmada() throws Exception {
        mvc.perform(get("/api/projetos/polos-regionais-ceara"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.areaAtuacao").value("Gerenciamento de programas"))
                .andExpect(jsonPath("$.contratante").value("Secretaria das Cidades do Estado do Ceará"))
                .andExpect(jsonPath("$.rotuloMapa").value("Limoeiro do Norte"))
                .andExpect(jsonPath("$.marco.dataRotulo").value("17/07/2016"))
                .andExpect(jsonPath("$.marco.texto").value(org.hamcrest.Matchers.containsString("8,7 km")))
                .andExpect(jsonPath("$.locais.length()").value(4))
                .andExpect(jsonPath("$.locais[0].codigo").value("avenida-do-contorno"))
                .andExpect(jsonPath("$.locais[0].precisao").value("APROXIMADA"))
                .andExpect(jsonPath("$.locais[1].precisao").value("MUNICIPAL"))
                .andExpect(jsonPath("$.fotos[0].reutilizacaoConfirmada").value(false))
                .andExpect(jsonPath("$.fotos[0].arquivo").doesNotExist())
                .andExpect(jsonPath("$.fotos[0].credito").value(org.hamcrest.Matchers.containsString("Marcos Studart")))
                .andExpect(jsonPath("$.fotos[0].fonte.url").value(org.hamcrest.Matchers.startsWith("https://www.ceara.gov.br/")));
    }

    @Test
    void pisfTemFotoComLicencaCcByQuePermiteRecorteEPontosDoEixoNorte() throws Exception {
        mvc.perform(get("/api/projetos/pisf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.municipio").value("Petrolina"))
                .andExpect(jsonPath("$.uf").value("PE"))
                .andExpect(jsonPath("$.areaAtuacao").value("Gerenciamento de programas"))
                .andExpect(jsonPath("$.marco.dataRotulo").value("26/06/2020"))
                .andExpect(jsonPath("$.marco.texto").value(org.hamcrest.Matchers.containsString("Reservatório Jati")))
                .andExpect(jsonPath("$.locais.length()").value(4))
                .andExpect(jsonPath("$.locais[0].codigo").value("petrolina"))
                .andExpect(jsonPath("$.locais[0].precisao").value("MUNICIPAL"))
                .andExpect(jsonPath("$.locais[1].nome").value("Reservatório Jati"))
                .andExpect(jsonPath("$.fotos[0].reutilizacaoConfirmada").value(true))
                .andExpect(jsonPath("$.fotos[0].permiteRecorte").value(true))
                .andExpect(jsonPath("$.fotos[0].arquivo").value("/media/pisf-eixo-norte-ceara-2020.jpg"))
                .andExpect(jsonPath("$.fotos[0].credito").value(org.hamcrest.Matchers.containsString("CC BY 2.0")))
                .andExpect(jsonPath("$.fotos[0].dataRegistro").value("2020-06-26"));
    }

    @Test
    void fotoDeManausNaoPermiteRecorteParaPreservarOEnquadramentoOriginal() throws Exception {
        mvc.perform(get("/api/projetos/prosamim"))
                .andExpect(jsonPath("$.fotos[0].permiteRecorte").value(false))
                .andExpect(jsonPath("$.fotos[1].permiteRecorte").value(false));
    }

    @Test
    void fichaDeFortalezaTrazMarcoDocumentadoEFotoSemReutilizacaoConfirmada() throws Exception {
        mvc.perform(get("/api/projetos/linha-leste-metro"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Linha Leste do Metrô"))
                .andExpect(jsonPath("$.marco.dataRotulo").value("12/05/2025"))
                .andExpect(jsonPath("$.marco.texto").value(org.hamcrest.Matchers.containsString("1.734 metros")))
                .andExpect(jsonPath("$.fotos.length()").value(1))
                .andExpect(jsonPath("$.fotos[0].reutilizacaoConfirmada").value(false))
                .andExpect(jsonPath("$.fotos[0].arquivo").doesNotExist())
                .andExpect(jsonPath("$.fotos[0].fonte.url").value(org.hamcrest.Matchers.startsWith("https://www.ce.gov.br/")));
    }

    @Test
    void fichaDeJoaoPessoaDestacaOComplexoBeiraRio() throws Exception {
        mvc.perform(get("/api/projetos/joao-pessoa-sustentavel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.destaque.titulo").value("Complexo Beira Rio"))
                .andExpect(jsonPath("$.marco.dataRotulo").value("22/07/2026"))
                .andExpect(jsonPath("$.fotos[0].reutilizacaoConfirmada").value(false))
                .andExpect(jsonPath("$.fotos[0].dataRegistro").value("2026-07-22"));
    }

    @Test
    void fichaDeManausTemAntesEDepoisComCreditoOriginal() throws Exception {
        mvc.perform(get("/api/projetos/prosamim"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.destaque.titulo").value("Parque Largo Mestre Chico"))
                .andExpect(jsonPath("$.marco.dataRotulo").value("julho de 2025"))
                .andExpect(jsonPath("$.fotos.length()").value(2))
                .andExpect(jsonPath("$.fotos[0].papel").value("ANTES"))
                .andExpect(jsonPath("$.fotos[1].papel").value("DEPOIS"))
                .andExpect(jsonPath("$.fotos[0].reutilizacaoConfirmada").value(true))
                .andExpect(jsonPath("$.fotos[0].credito").value(org.hamcrest.Matchers.containsString("UGPE.AM.GOV.BR")))
                .andExpect(jsonPath("$.fotos[0].largura").value(628))
                .andExpect(jsonPath("$.fotos[1].altura").value(501));
    }

    @Test
    void linhaLesteTemEstacaoColegioMilitarComoLocalPrincipalComFonteGeografica() throws Exception {
        mvc.perform(get("/api/projetos/linha-leste-metro"))
                .andExpect(jsonPath("$.locais[0].nome").value("Estação Colégio Militar"))
                .andExpect(jsonPath("$.locais[0].principal").value(true))
                .andExpect(jsonPath("$.locais[0].precisao").value("EXATA"))
                .andExpect(jsonPath("$.locais[0].latitude").value(-3.73008))
                .andExpect(jsonPath("$.locais[0].longitude").value(-38.51771))
                .andExpect(jsonPath("$.locais[0].fonte.url").value("https://www.openstreetmap.org/node/6943941989"))
                .andExpect(jsonPath("$.latitude").value(-3.73008));
    }

    @Test
    void projetoInexistenteRetorna404EmPortugues() throws Exception {
        mvc.perform(get("/api/projetos/nao-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"));
    }
}
