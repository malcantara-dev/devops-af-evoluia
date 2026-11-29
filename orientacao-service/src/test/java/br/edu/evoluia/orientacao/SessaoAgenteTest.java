package br.edu.evoluia.orientacao;

import br.edu.evoluia.orientacao.domain.agente.Escopo;
import br.edu.evoluia.orientacao.domain.agente.Ferramenta;
import br.edu.evoluia.orientacao.domain.agente.SessaoAgente;
import br.edu.evoluia.orientacao.domain.agente.StatusPasso;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** RF04: regras do dominio do agente, sem Spring e sem LLM. */
class SessaoAgenteTest {

    final Instant agora = Instant.parse("2026-12-01T10:00:00Z");

    @Test
    void sessaoSoTerminaQuandoNaoHaAcaoEsperandoAprovacao() {
        SessaoAgente s = SessaoAgente.iniciar(1L, "evoluir", Set.of(Escopo.ESCREVER_MATRICULA), agora);
        s.registrar(Ferramenta.MATRICULAR_EM_CURSO, Map.of("cursoId", "8"), "proximo passo",
                StatusPasso.AGUARDANDO_APROVACAO, null);

        assertThat(s.getStatus()).isEqualTo(SessaoAgente.Status.AGUARDANDO_APROVACAO);
        s.decidir(1, StatusPasso.APROVADO_E_EXECUTADO, "matricula criada");
        assertThat(s.getStatus()).isEqualTo(SessaoAgente.Status.CONCLUIDA);
    }

    @Test
    void naoDaParaAprovarDuasVezesNemAprovarLeitura() {
        SessaoAgente s = SessaoAgente.iniciar(1L, "", Set.of(Escopo.LER_COMPETENCIA), agora);
        s.registrar(Ferramenta.CONSULTAR_NIVEL_COMPETENCIA, Map.of(), "diagnostico", StatusPasso.EXECUTADO, "INICIANTE");

        assertThatThrownBy(() -> s.decidir(1, StatusPasso.APROVADO_E_EXECUTADO, "x"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> s.decidir(9, StatusPasso.REJEITADO, "x"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cadaFerramentaPertenceAUmAgenteEExigeUmEscopo() {
        assertThat(Ferramenta.MATRICULAR_EM_CURSO.alteraDados()).isTrue();
        assertThat(Ferramenta.RECOMENDAR_CURSOS_RAG.alteraDados()).isFalse();
        assertThat(Ferramenta.CONSULTAR_NIVEL_COMPETENCIA.agente()).isEqualTo(Ferramenta.Agente.DIAGNOSTICO);
        assertThat(Ferramenta.AGENDAR_ACOMPANHAMENTO.escopo()).isEqualTo(Escopo.ESCREVER_ACOMPANHAMENTO);
    }

    @Test
    void consentimentoVazioNaoAutorizaNada() {
        SessaoAgente s = SessaoAgente.iniciar(2L, "", Set.of(), agora);
        assertThat(Escopo.values()).noneMatch(s::autorizou);
    }
}
