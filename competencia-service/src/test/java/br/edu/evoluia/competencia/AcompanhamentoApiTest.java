package br.edu.evoluia.competencia;

import br.edu.evoluia.competencia.adapter.in.messaging.EventosTreinamentoListener;
import br.edu.evoluia.competencia.adapter.in.messaging.EventosTreinamentoListener.EventoMensagem;
import br.edu.evoluia.competencia.application.port.in.SolicitarTreinamentoUseCase;
import br.edu.evoluia.competencia.application.port.out.PublicadorDeTreinamentoPort;
import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** RF05 de ponta a ponta no servico: evento do worker -> listener -> banco -> GET de acompanhamento. */
@SpringBootTest
@AutoConfigureMockMvc
class AcompanhamentoApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    SolicitarTreinamentoUseCase treinamentos;

    @Autowired
    EventosTreinamentoListener listener;

    @MockitoBean
    PublicadorDeTreinamentoPort broker;

    @Test
    void mostraOAndamentoEALinhaDoTempoDoTreinamento() throws Exception {
        given(broker.publicar(any())).willReturn(true);
        SolicitacaoTreinamento s = treinamentos.solicitar("gestor", "novas avaliacoes");
        String id = s.getId().toString();

        listener.aoReceber(new EventoMensagem(id, "EM_TREINAMENTO", 10, "Carregando o dataset", null, null, null,
                null, "2026-12-01T10:00:01Z"));
        mvc.perform(get("/api/treinamentos/" + id).headers(Cabecalhos.gestor()))
                .andExpect(jsonPath("$.status").value("EM_TREINAMENTO"))
                .andExpect(jsonPath("$.progresso").value(10));

        listener.aoReceber(new EventoMensagem(id, "CONCLUIDA", 100, "Modelo publicado", "v20261201100003", 0.84,
                0.83, null, "2026-12-01T10:00:03Z"));
        mvc.perform(get("/api/treinamentos/" + id).headers(Cabecalhos.gestor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.versaoModelo").value("v20261201100003"))
                .andExpect(jsonPath("$.historico.length()").value(2))
                .andExpect(jsonPath("$.historico[0].etapa").value("Carregando o dataset"));
    }

    @Test
    void eventoMalformadoEDescartadoSemDerrubarOConsumidor() {
        listener.aoReceber(new EventoMensagem("nao-e-uuid", "EM_TREINAMENTO", 10, null, null, null, null, null, null));
    }
}
