package br.edu.evoluia.orientacao;

import br.edu.evoluia.orientacao.application.port.out.GeradorDeTextoPort;
import br.edu.evoluia.orientacao.application.service.RecomendacaoService;
import br.edu.evoluia.orientacao.application.service.RecomendacaoService.RespostaLlm;
import br.edu.evoluia.orientacao.domain.CursoCatalogo;
import br.edu.evoluia.orientacao.domain.ModoGeracao;
import br.edu.evoluia.orientacao.domain.Recomendacao;
import br.edu.evoluia.orientacao.domain.TrechoDocumento;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class RecomendacaoServiceTest {

    static final List<CursoCatalogo> CATALOGO = List.of(
            new CursoCatalogo(5L, "Spring Boot do Zero à API"),
            new CursoCatalogo(6L, "Testes Automatizados com JUnit e TDD"),
            new CursoCatalogo(8L, "Mensageria com RabbitMQ"));

    static final List<TrechoDocumento> TRECHOS = List.of(
            new TrechoDocumento("trilha-intermediaria", "Trilha de Desenvolvimento de Servicos", "Cursos da trilha",
                    "1. Spring Boot do Zero a API: controllers. 4. Mensageria com RabbitMQ: filas.", 4.2),
            new TrechoDocumento("trilha-intermediaria", "Trilha de Desenvolvimento de Servicos", "Ordem sugerida",
                    "Testes Automatizados com JUnit e TDD vem junto.", 2.1));

    /** LLM falso: devolve o que o teste mandar e guarda o que recebeu. */
    static class LlmFalso implements GeradorDeTextoPort {
        final boolean configurado;
        final RespostaLlm resposta;
        final List<String> pedidos = new ArrayList<>();

        LlmFalso(boolean configurado, RespostaLlm resposta) {
            this.configurado = configurado;
            this.resposta = resposta;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> Optional<T> gerar(String sistema, String pedido, Class<T> formato) {
            pedidos.add(pedido);
            return Optional.ofNullable((T) resposta);
        }

        @Override
        public boolean disponivel() {
            return configurado;
        }
    }

    final List<String> consultas = new ArrayList<>();

    RecomendacaoService servico(GeradorDeTextoPort llm, List<TrechoDocumento> trechos, String nivel) {
        return new RecomendacaoService(id -> Optional.ofNullable(nivel), (consulta, k) -> {
            consultas.add(consulta);
            return trechos;
        }, () -> CATALOGO, llm);
    }

    @Test
    void comLlmUsaARespostaGeradaMasComOTituloDoCatalogo() {
        var llm = new LlmFalso(true, new RespostaLlm("Foque em servicos.", List.of(
                new RespostaLlm.Item(8L, "Voce ja conhece REST; filas sao o proximo passo.",
                        List.of("trilha-intermediaria#Cursos da trilha", "fonte-inventada#x")))));

        Recomendacao r = servico(llm, TRECHOS, "INTERMEDIARIO").recomendar(1L, "aprender mensageria");

        assertThat(r.modo()).isEqualTo(ModoGeracao.LLM);
        assertThat(r.cursos()).singleElement().satisfies(c -> {
            assertThat(c.titulo()).isEqualTo("Mensageria com RabbitMQ");
            assertThat(c.fontes()).containsExactly("trilha-intermediaria#Cursos da trilha");
        });
        assertThat(llm.pedidos.get(0)).contains("INTERMEDIARIO", "8 - Mensageria com RabbitMQ",
                "[trilha-intermediaria#Cursos da trilha]");
        assertThat(consultas.get(0)).contains("intermediario", "aprender mensageria");
    }

    @Test
    void cursoInventadoPeloLlmEDescartadoEVoltaParaOFallback() {
        var llm = new LlmFalso(true, new RespostaLlm("Faca o curso X.",
                List.of(new RespostaLlm.Item(999L, "curso que nao existe", List.of()))));

        Recomendacao r = servico(llm, TRECHOS, "INTERMEDIARIO").recomendar(1L, "");

        assertThat(r.modo()).isEqualTo(ModoGeracao.FALLBACK);
        assertThat(r.cursos()).extracting("cursoId").doesNotContain(999L);
        assertThat(r.observacao()).contains("sem cursos validos");
    }

    @Test
    void semLlmRecomendaDeFormaExtrativaNaOrdemDosTrechos() {
        Recomendacao r = servico(new LlmFalso(false, null), TRECHOS, "INTERMEDIARIO").recomendar(1L, "");

        assertThat(r.modo()).isEqualTo(ModoGeracao.FALLBACK);
        assertThat(r.cursos()).extracting("titulo")
                .containsExactly("Spring Boot do Zero à API", "Mensageria com RabbitMQ", "Testes Automatizados com JUnit e TDD");
        assertThat(r.cursos().get(0).fontes()).containsExactly("trilha-intermediaria#Cursos da trilha");
    }

    @Test
    void llmForaDoArNaoDerrubaARecomendacao() {
        Recomendacao r = servico(new LlmFalso(true, null), TRECHOS, null).recomendar(2L, "");

        assertThat(r.modo()).isEqualTo(ModoGeracao.FALLBACK);
        assertThat(r.nivel()).isEqualTo("NAO_AVALIADO");
        assertThat(r.cursos()).isNotEmpty();
        assertThat(r.observacao()).contains("indisponivel");
    }

    @Test
    void semTrechosNaoInventaRecomendacao() {
        Recomendacao r = servico(new LlmFalso(true, null), List.of(), "AVANCADO").recomendar(3L, "culinaria");

        assertThat(r.cursos()).isEmpty();
        assertThat(r.resumo()).contains("Nao encontrei");
    }
}
