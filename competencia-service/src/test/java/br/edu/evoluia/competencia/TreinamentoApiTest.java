package br.edu.evoluia.competencia;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sobe a aplicacao inteira SEM RabbitMQ e SEM ml-service: o pedido de treino continua sendo aceito
 * (202) e fica RECEBIDA no banco esperando o broker voltar. E a prova automatizada do RNF02.
 */
@SpringBootTest(properties = "spring.rabbitmq.port=1")
@AutoConfigureMockMvc
class TreinamentoApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void aceitaOPedidoMesmoComBrokerEMlForaDoAr() throws Exception {
        String corpo = mvc.perform(post("/api/treinamentos").headers(Cabecalhos.gestor())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"novas avaliacoes\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("RECEBIDA"))
                .andReturn().getResponse().getContentAsString();

        String id = corpo.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");
        mvc.perform(get("/api/treinamentos/" + id).headers(Cabecalhos.gestor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitante").value("gestor"))
                .andExpect(jsonPath("$.tentativasDePublicacao").value(1));
    }

    @Test
    void colaboradorNaoSolicitaTreinamento() throws Exception {
        mvc.perform(post("/api/treinamentos").headers(Cabecalhos.colaborador(1))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"x\"}"))
                .andExpect(status().isForbidden());
    }
}
