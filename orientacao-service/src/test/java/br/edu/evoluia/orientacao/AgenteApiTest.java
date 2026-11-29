package br.edu.evoluia.orientacao;

import br.edu.evoluia.orientacao.application.port.out.BuscaDocumentosPort;
import br.edu.evoluia.orientacao.application.port.out.CatalogoCursosPort;
import br.edu.evoluia.orientacao.application.port.out.MatriculasPort;
import br.edu.evoluia.orientacao.application.port.out.MatriculasPort.MatriculaAtual;
import br.edu.evoluia.orientacao.application.port.out.NivelCompetenciaPort;
import br.edu.evoluia.orientacao.domain.CursoCatalogo;
import br.edu.evoluia.orientacao.domain.TrechoDocumento;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** RF04 pela API, com banco (H2) e sem LLM: sessao -> aprovacao -> matricula no Core -> persistencia. */
@SpringBootTest(properties = "spring.ai.openai.api-key=sem-chave")
@AutoConfigureMockMvc
class AgenteApiTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BuscaDocumentosPort documentos;

    @MockitoBean
    CatalogoCursosPort catalogo;

    @MockitoBean
    NivelCompetenciaPort niveis;

    @MockitoBean
    MatriculasPort matriculas;

    static HttpHeaders colaborador(long id) {
        HttpHeaders h = new HttpHeaders();
        h.add("X-Usuario-Login", "colaborador" + id);
        h.add("X-Usuario-Papel", "COLABORADOR");
        h.add("X-Colaborador-Id", String.valueOf(id));
        return h;
    }

    @Test
    void conduzASessaoEExecutaAMatriculaSoDepoisDaAprovacao() throws Exception {
        given(niveis.nivelAtual(anyLong())).willReturn(Optional.of("INICIANTE"));
        given(catalogo.listar()).willReturn(List.of(new CursoCatalogo(3L, "HTTP e APIs REST na Prática")));
        given(documentos.buscar(anyString(), anyInt())).willReturn(List.of(new TrechoDocumento("trilha-iniciante",
                "Trilha de Fundamentos", "Cursos da trilha", "3. HTTP e APIs REST na Prática: verbos HTTP.", 3.0)));
        given(matriculas.listar(anyLong())).willReturn(List.of());
        given(matriculas.matricular(4L, 3L)).willReturn(new MatriculaAtual(77L, "HTTP e APIs REST na Prática", "EM_ANDAMENTO"));

        String corpo = mvc.perform(post("/api/orientacao/agentes/sessoes").headers(colaborador(4))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"colaboradorId":4,"objetivo":"comecar com APIs","consentimentos":
                                 ["LER_COMPETENCIA","LER_MATRICULAS","LER_DOCUMENTOS","ESCREVER_MATRICULA","ESCREVER_ACOMPANHAMENTO"]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AGUARDANDO_APROVACAO"))
                .andExpect(jsonPath("$.passos[3].ferramenta").value("MATRICULAR_EM_CURSO"))
                .andExpect(jsonPath("$.passos[3].agente").value("ACOMPANHAMENTO"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(corpo, "$.id");
        then(matriculas).should(org.mockito.Mockito.never()).matricular(anyLong(), anyLong());

        mvc.perform(post("/api/orientacao/agentes/sessoes/{id}/passos/4/aprovar", id).headers(colaborador(4)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passos[3].status").value("APROVADO_E_EXECUTADO"));
        mvc.perform(post("/api/orientacao/agentes/sessoes/{id}/passos/5/aprovar", id).headers(colaborador(4)))
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));
        then(matriculas).should().matricular(eq(4L), eq(3L));

        mvc.perform(get("/api/orientacao/acompanhamentos").headers(colaborador(4)).param("colaboradorId", "4"))
                .andExpect(jsonPath("$[0].meta").value("Concluir HTTP e APIs REST na Prática em 30 dias, estudando 4 horas por semana"));
        mvc.perform(get("/api/orientacao/agentes/sessoes/{id}", id).headers(colaborador(4)))
                .andExpect(jsonPath("$.passos.length()").value(5));
        mvc.perform(get("/api/orientacao/agentes/sessoes/{id}", id).headers(colaborador(9)))
                .andExpect(status().isForbidden());
    }

    @Test
    void naoDeixaAprovarDeNovoUmaAcaoJaDecidida() throws Exception {
        given(niveis.nivelAtual(anyLong())).willReturn(Optional.empty());
        String corpo = mvc.perform(post("/api/orientacao/agentes/sessoes").headers(colaborador(5))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"colaboradorId\":5,\"consentimentos\":[\"ESCREVER_ACOMPANHAMENTO\"]}"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(corpo, "$.id");

        mvc.perform(post("/api/orientacao/agentes/sessoes/{id}/passos/4/rejeitar", id).headers(colaborador(5)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/orientacao/agentes/sessoes/{id}/passos/4/aprovar", id).headers(colaborador(5)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void auditoriaSoParaOGestorESemIdentidadeNada() throws Exception {
        HttpHeaders gestor = new HttpHeaders();
        gestor.add("X-Usuario-Login", "gestor");
        gestor.add("X-Usuario-Papel", "GESTOR");
        mvc.perform(get("/api/orientacao/auditoria").headers(gestor)).andExpect(status().isOk())
                .andExpect(jsonPath("$.protecaoLlm.dadosPessoaisMascarados").exists());
        mvc.perform(get("/api/orientacao/auditoria").headers(colaborador(1))).andExpect(status().isForbidden());
        mvc.perform(get("/api/orientacao/agentes/sessoes").param("colaboradorId", "1")).andExpect(status().isUnauthorized());
    }
}
