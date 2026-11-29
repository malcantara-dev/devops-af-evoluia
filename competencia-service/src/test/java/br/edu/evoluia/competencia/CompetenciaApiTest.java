package br.edu.evoluia.competencia;

import br.edu.evoluia.competencia.application.ClassificadorIndisponivelException;
import br.edu.evoluia.competencia.application.port.out.ClassificadorDeCompetenciaPort;
import br.edu.evoluia.competencia.domain.Classificacao;
import br.edu.evoluia.competencia.domain.NivelCompetencia;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CompetenciaApiTest {

    static final String AVALIACAO = """
            {"colaboradorId": %d, "mesesExperiencia": 30, "cursosConcluidos": 8, "mediaAvaliacoes": 8.2,
             "horasEstudoSemana": 6, "notaTesteTecnico": 74, "conheceRest": true, "conheceBancoDados": true}""";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ClassificadorDeCompetenciaPort classificador;

    @Test
    void classificaGuardaEDevolveONivelAtual() throws Exception {
        given(classificador.classificar(any())).willReturn(new Classificacao(NivelCompetencia.INTERMEDIARIO, 0.77,
                Map.of("INTERMEDIARIO", 0.77, "AVANCADO", 0.2, "INICIANTE", 0.03), "v20261201"));

        mvc.perform(post("/api/competencias/avaliacoes").headers(Cabecalhos.colaborador(10))
                        .contentType(MediaType.APPLICATION_JSON).content(AVALIACAO.formatted(10)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.classificacao.nivel").value("INTERMEDIARIO"))
                .andExpect(jsonPath("$.classificacao.versaoModelo").value("v20261201"));

        mvc.perform(get("/api/competencias/colaboradores/10/nivel").headers(Cabecalhos.colaborador(10)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.colaboradorId").value(10))
                .andExpect(jsonPath("$.classificacao.probabilidades.AVANCADO").value(0.2));
    }

    @Test
    void semAvaliacaoNaoHaNivel() throws Exception {
        mvc.perform(get("/api/competencias/colaboradores/999/nivel").headers(Cabecalhos.gestor()))
                .andExpect(status().isNotFound());
    }

    @Test
    void mlForaDoArViraServiceUnavailable() throws Exception {
        given(classificador.classificar(any()))
                .willThrow(new ClassificadorIndisponivelException("Servico de ML indisponivel no momento", null));

        mvc.perform(post("/api/competencias/avaliacoes").headers(Cabecalhos.gestor())
                        .contentType(MediaType.APPLICATION_JSON).content(AVALIACAO.formatted(11)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensagem").value("Servico de ML indisponivel no momento"));
    }

    @Test
    void colaboradorNaoAvaliaNemConsultaOutroColaborador() throws Exception {
        mvc.perform(post("/api/competencias/avaliacoes").headers(Cabecalhos.colaborador(1))
                        .contentType(MediaType.APPLICATION_JSON).content(AVALIACAO.formatted(2)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/competencias/colaboradores/2/avaliacoes").headers(Cabecalhos.colaborador(1)))
                .andExpect(status().isForbidden());
    }

    @Test
    void semIdentidadeDoGatewayNaoAtende() throws Exception {
        mvc.perform(get("/api/competencias/colaboradores/1/avaliacoes")).andExpect(status().isUnauthorized());
    }

    @Test
    void validaOsCamposDaAvaliacao() throws Exception {
        mvc.perform(post("/api/competencias/avaliacoes").headers(Cabecalhos.colaborador(12))
                        .contentType(MediaType.APPLICATION_JSON).content(AVALIACAO.formatted(12).replace("8.2", "12")))
                .andExpect(status().isBadRequest());
    }
}
