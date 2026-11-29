package br.edu.evoluia.orientacao;

import br.edu.evoluia.orientacao.adapter.out.ai.SpringAiGeradorAdapter;
import br.edu.evoluia.orientacao.application.ServicoIndisponivelException;
import br.edu.evoluia.orientacao.application.port.out.BuscaDocumentosPort;
import br.edu.evoluia.orientacao.application.port.out.CatalogoCursosPort;
import br.edu.evoluia.orientacao.application.port.out.NivelCompetenciaPort;
import br.edu.evoluia.orientacao.domain.CursoCatalogo;
import br.edu.evoluia.orientacao.domain.TrechoDocumento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sobe o servico com o Spring AI real, mas sem chave: prova que ele sobe e responde em FALLBACK. */
@SpringBootTest(properties = "spring.ai.openai.api-key=sem-chave")
@AutoConfigureMockMvc
class RecomendacaoApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    SpringAiGeradorAdapter llm;

    @MockitoBean
    BuscaDocumentosPort documentos;

    @MockitoBean
    CatalogoCursosPort catalogo;

    @MockitoBean
    NivelCompetenciaPort niveis;

    @Test
    void semChaveDoLlmRespondeComRecomendacaoExtrativa() throws Exception {
        assertThat(llm.disponivel()).isFalse();
        given(niveis.nivelAtual(anyLong())).willReturn(Optional.of("INICIANTE"));
        given(catalogo.listar()).willReturn(List.of(new CursoCatalogo(1L, "Fundamentos de Java e Orientação a Objetos")));
        given(documentos.buscar(anyString(), anyInt())).willReturn(List.of(new TrechoDocumento("trilha-iniciante",
                "Trilha de Fundamentos", "Ordem sugerida", "Comece por Fundamentos de Java e Orientação a Objetos.", 3.0)));

        mvc.perform(post("/api/orientacao/recomendacoes").header("X-Usuario-Login", "ana")
                        .header("X-Usuario-Papel", "COLABORADOR").header("X-Colaborador-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"colaboradorId\":1,\"objetivo\":\"comecar na area\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modo").value("FALLBACK"))
                .andExpect(jsonPath("$.nivel").value("INICIANTE"))
                .andExpect(jsonPath("$.cursos[0].cursoId").value(1))
                .andExpect(jsonPath("$.fontes[0].documentoId").value("trilha-iniciante"));
    }

    @Test
    void baseDeDocumentosForaDoArVira503() throws Exception {
        given(documentos.buscar(anyString(), anyInt()))
                .willThrow(new ServicoIndisponivelException("Base de documentos institucionais indisponivel", null));

        mvc.perform(post("/api/orientacao/recomendacoes").header("X-Usuario-Login", "gestor")
                        .header("X-Usuario-Papel", "GESTOR").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"colaboradorId\":1}"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void colaboradorNaoPedeRecomendacaoParaOutro() throws Exception {
        mvc.perform(post("/api/orientacao/recomendacoes").header("X-Usuario-Login", "ana")
                        .header("X-Usuario-Papel", "COLABORADOR").header("X-Colaborador-Id", "1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"colaboradorId\":2}"))
                .andExpect(status().isForbidden());
    }
}
