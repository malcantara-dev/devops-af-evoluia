package br.edu.evoluia.competencia;

import br.edu.evoluia.competencia.domain.EventoTreinamento;
import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;
import br.edu.evoluia.competencia.domain.StatusTreinamento;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** RF05: regras do andamento do treinamento, testadas so no dominio. */
class AcompanhamentoTreinamentoTest {

    final Instant agora = Instant.parse("2026-12-01T10:00:00Z");

    SolicitacaoTreinamento naFila() {
        SolicitacaoTreinamento s = SolicitacaoTreinamento.nova("gestor", "retreino", 42, agora);
        s.marcarNaFila(agora);
        return s;
    }

    EventoTreinamento evento(SolicitacaoTreinamento s, StatusTreinamento status, int progresso) {
        return new EventoTreinamento(s.getId(), status, progresso, "etapa " + progresso, null, null, null, null,
                agora.plusSeconds(progresso));
    }

    @Test
    void acompanhaDoInicioAoFimComAsMetricasDoModelo() {
        SolicitacaoTreinamento s = naFila();

        s.aplicar(evento(s, StatusTreinamento.EM_TREINAMENTO, 10));
        s.aplicar(evento(s, StatusTreinamento.EM_TREINAMENTO, 60));
        s.aplicar(new EventoTreinamento(s.getId(), StatusTreinamento.CONCLUIDA, 100, "Modelo publicado",
                "v20261201100000", 0.84, 0.83, null, agora.plusSeconds(120)));

        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.CONCLUIDA);
        assertThat(s.getProgresso()).isEqualTo(100);
        assertThat(s.getVersaoModelo()).isEqualTo("v20261201100000");
        assertThat(s.getAcuracia()).isEqualTo(0.84);
        assertThat(s.getHistorico()).hasSize(3);
    }

    @Test
    void progressoNuncaAndaParaTrasComEventoAtrasado() {
        SolicitacaoTreinamento s = naFila();
        s.aplicar(evento(s, StatusTreinamento.EM_TREINAMENTO, 60));

        boolean aplicado = s.aplicar(evento(s, StatusTreinamento.EM_TREINAMENTO, 30));

        assertThat(aplicado).isFalse();
        assertThat(s.getProgresso()).isEqualTo(60);
    }

    @Test
    void estadoFinalNaoMudaComEventoRepetido() {
        SolicitacaoTreinamento s = naFila();
        s.aplicar(new EventoTreinamento(s.getId(), StatusTreinamento.FALHOU, 30, "Falha", null, null, null,
                "dataset vazio", agora));

        assertThat(s.aplicar(evento(s, StatusTreinamento.EM_TREINAMENTO, 85))).isFalse();
        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.FALHOU);
        assertThat(s.getMensagem()).isEqualTo("dataset vazio");
    }

    @Test
    void workerMaisRapidoQueAGravacaoDoNaFilaNaoVoltaOStatus() {
        SolicitacaoTreinamento s = SolicitacaoTreinamento.nova("gestor", "", 42, agora);
        s.aplicar(evento(s, StatusTreinamento.EM_TREINAMENTO, 10));

        s.marcarNaFila(agora);

        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.EM_TREINAMENTO);
    }
}
