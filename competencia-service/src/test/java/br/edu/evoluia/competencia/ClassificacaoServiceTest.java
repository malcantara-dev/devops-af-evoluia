package br.edu.evoluia.competencia;

import br.edu.evoluia.competencia.application.port.out.AvaliacaoRepositorioPort;
import br.edu.evoluia.competencia.application.port.out.ClassificadorDeCompetenciaPort;
import br.edu.evoluia.competencia.application.service.ClassificacaoService;
import br.edu.evoluia.competencia.domain.AvaliacaoCompetencia;
import br.edu.evoluia.competencia.domain.Classificacao;
import br.edu.evoluia.competencia.domain.NivelCompetencia;
import br.edu.evoluia.competencia.domain.ResultadoAvaliacao;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClassificacaoServiceTest {

    static final AvaliacaoCompetencia AVALIACAO = new AvaliacaoCompetencia(24, 6, 8.0, 6, 70, true, false);

    /** Adapter em memoria da porta de persistencia: o caso de uso roda sem banco. */
    static class RepositorioEmMemoria implements AvaliacaoRepositorioPort {
        final List<ResultadoAvaliacao> itens = new ArrayList<>();

        public ResultadoAvaliacao salvar(ResultadoAvaliacao r) {
            ResultadoAvaliacao salvo = new ResultadoAvaliacao((long) itens.size() + 1, r.colaboradorId(), r.avaliacao(),
                    r.classificacao(), r.avaliadoEm(), r.latenciaMs());
            itens.add(salvo);
            return salvo;
        }

        public List<ResultadoAvaliacao> listarPorColaborador(Long id) {
            return itens.stream().filter(r -> r.colaboradorId().equals(id)).toList();
        }

        public Optional<ResultadoAvaliacao> ultimaDoColaborador(Long id) {
            return listarPorColaborador(id).stream().max(Comparator.comparing(ResultadoAvaliacao::id));
        }
    }

    static ClassificadorDeCompetenciaPort classificadorFixo(NivelCompetencia nivel) {
        return new ClassificadorDeCompetenciaPort() {
            public Classificacao classificar(AvaliacaoCompetencia a) {
                return new Classificacao(nivel, 0.82, Map.of(nivel.name(), 0.82), "v-teste");
            }

            public Map<String, Object> modeloAtual() {
                return Map.of("versao", "v-teste");
            }
        };
    }

    final Clock relogio = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void classificaEGuardaNoHistoricoDoColaborador() {
        RepositorioEmMemoria repo = new RepositorioEmMemoria();
        ClassificacaoService service = new ClassificacaoService(classificadorFixo(NivelCompetencia.INTERMEDIARIO), repo, relogio);

        ResultadoAvaliacao resultado = service.classificar(7L, AVALIACAO);

        assertThat(resultado.id()).isEqualTo(1L);
        assertThat(resultado.classificacao().nivel()).isEqualTo(NivelCompetencia.INTERMEDIARIO);
        assertThat(resultado.classificacao().versaoModelo()).isEqualTo("v-teste");
        assertThat(service.historico(7L)).hasSize(1);
    }

    @Test
    void nivelAtualEhOdaUltimaAvaliacao() {
        RepositorioEmMemoria repo = new RepositorioEmMemoria();
        new ClassificacaoService(classificadorFixo(NivelCompetencia.INICIANTE), repo, relogio).classificar(3L, AVALIACAO);
        ClassificacaoService depois = new ClassificacaoService(classificadorFixo(NivelCompetencia.AVANCADO), repo, relogio);
        depois.classificar(3L, AVALIACAO);

        assertThat(depois.nivelAtual(3L)).get()
                .extracting(r -> r.classificacao().nivel()).isEqualTo(NivelCompetencia.AVANCADO);
        assertThat(depois.nivelAtual(99L)).isEmpty();
    }

    @Test
    void exigeColaborador() {
        ClassificacaoService service = new ClassificacaoService(classificadorFixo(NivelCompetencia.INICIANTE),
                new RepositorioEmMemoria(), relogio);
        assertThatThrownBy(() -> service.classificar(null, AVALIACAO)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dominioRejeitaAvaliacaoForaDaFaixa() {
        assertThatThrownBy(() -> new AvaliacaoCompetencia(10, 2, 11.0, 4, 50, true, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mediaAvaliacoes");
    }
}
