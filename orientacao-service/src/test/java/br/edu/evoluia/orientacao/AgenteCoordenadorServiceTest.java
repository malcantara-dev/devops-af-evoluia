package br.edu.evoluia.orientacao;

import br.edu.evoluia.orientacao.application.port.out.AuditoriaPort;
import br.edu.evoluia.orientacao.application.port.out.GeradorDeTextoPort;
import br.edu.evoluia.orientacao.application.port.out.MatriculasPort;
import br.edu.evoluia.orientacao.application.port.out.SessaoAgenteRepositorioPort;
import br.edu.evoluia.orientacao.application.seguranca.AcessoNegadoException;
import br.edu.evoluia.orientacao.application.seguranca.GuardiaoDeFerramentas;
import br.edu.evoluia.orientacao.application.seguranca.Identidade;
import br.edu.evoluia.orientacao.application.service.AgenteCoordenadorService;
import br.edu.evoluia.orientacao.application.service.AgenteCoordenadorService.PlanoDeAcoes;
import br.edu.evoluia.orientacao.application.service.PoliticaDeConsentimento;
import br.edu.evoluia.orientacao.domain.CursoRecomendado;
import br.edu.evoluia.orientacao.domain.ModoGeracao;
import br.edu.evoluia.orientacao.domain.Recomendacao;
import br.edu.evoluia.orientacao.domain.agente.Acompanhamento;
import br.edu.evoluia.orientacao.domain.agente.Escopo;
import br.edu.evoluia.orientacao.domain.agente.Ferramenta;
import br.edu.evoluia.orientacao.domain.agente.PassoPlano;
import br.edu.evoluia.orientacao.domain.agente.RegistroAuditoria;
import br.edu.evoluia.orientacao.domain.agente.SessaoAgente;
import br.edu.evoluia.orientacao.domain.agente.StatusPasso;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** RF04: o agente coordena diagnostico, recomendacao e acompanhamento, sempre com autorizacao do usuario. */
class AgenteCoordenadorServiceTest {

    static final Set<Escopo> TUDO = EnumSet.allOf(Escopo.class);
    static final Identidade ANA = new Identidade("ana", Identidade.Papel.COLABORADOR, 1L);
    static final Identidade GESTOR = new Identidade("gestor", Identidade.Papel.GESTOR, null);
    final Clock relogio = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);

    static class Repositorio implements SessaoAgenteRepositorioPort {
        final Map<UUID, SessaoAgente> sessoes = new HashMap<>();
        final List<Acompanhamento> acompanhamentos = new ArrayList<>();

        public SessaoAgente salvar(SessaoAgente s) { sessoes.put(s.getId(), s); return s; }
        public Optional<SessaoAgente> buscar(UUID id) { return Optional.ofNullable(sessoes.get(id)); }
        public List<SessaoAgente> listarPorColaborador(Long id) { return List.copyOf(sessoes.values()); }
        public Acompanhamento salvarAcompanhamento(Acompanhamento a) { acompanhamentos.add(a); return a; }
        public List<Acompanhamento> acompanhamentosDoColaborador(Long id) { return acompanhamentos; }
    }

    static class Matriculas implements MatriculasPort {
        final List<Long> criadas = new ArrayList<>();
        public List<MatriculaAtual> listar(Long id) { return List.of(new MatriculaAtual(1L, "Spring Boot do Zero à API", "EM_ANDAMENTO")); }
        public MatriculaAtual matricular(Long colaboradorId, Long cursoId) {
            criadas.add(cursoId);
            return new MatriculaAtual(10L, "Mensageria com RabbitMQ", "EM_ANDAMENTO");
        }
    }

    record Llm(boolean disponivel, Object resposta) implements GeradorDeTextoPort {
        @SuppressWarnings("unchecked")
        public <T> Optional<T> gerar(String s, String p, Class<T> f) { return Optional.ofNullable((T) resposta); }
    }

    static final Recomendacao RECOMENDACAO = new Recomendacao(1L, "INTERMEDIARIO", "mensageria", "resumo", List.of(
            new CursoRecomendado(5L, "Spring Boot do Zero à API", "ja em andamento", List.of()),
            new CursoRecomendado(8L, "Mensageria com RabbitMQ", "trilha intermediaria", List.of("trilha#Cursos"))),
            List.of(), ModoGeracao.FALLBACK, null);

    final List<RegistroAuditoria> auditoria = new ArrayList<>();
    final AuditoriaPort trilha = new AuditoriaPort() {
        public void registrar(RegistroAuditoria r) { auditoria.add(r); }
        public List<RegistroAuditoria> recentes(int n) { return auditoria; }
    };
    final Repositorio repositorio = new Repositorio();
    final Matriculas matriculas = new Matriculas();

    AgenteCoordenadorService agente(GeradorDeTextoPort llm) {
        return new AgenteCoordenadorService(id -> Optional.of("INTERMEDIARIO"), matriculas, (id, obj) -> RECOMENDACAO,
                llm, repositorio,
                new GuardiaoDeFerramentas(new PoliticaDeConsentimento(), trilha, relogio), relogio);
    }

    @Test
    void comConsentimentoTotalLeAutomaticamenteMasSoPropoeAsEscritas() {
        SessaoAgente s = agente(new Llm(false, null)).iniciarSessao(ANA, 1L, "mensageria", TUDO);

        assertThat(s.getPassos()).extracting(PassoPlano::getFerramenta).containsExactly(
                Ferramenta.CONSULTAR_NIVEL_COMPETENCIA, Ferramenta.CONSULTAR_MATRICULAS, Ferramenta.RECOMENDAR_CURSOS_RAG,
                Ferramenta.MATRICULAR_EM_CURSO, Ferramenta.AGENDAR_ACOMPANHAMENTO);
        assertThat(s.getPassos().subList(0, 3)).allMatch(p -> p.getStatus() == StatusPasso.EXECUTADO);
        assertThat(s.getPassos().subList(3, 5)).allMatch(p -> p.getStatus() == StatusPasso.AGUARDANDO_APROVACAO);
        assertThat(s.passo(4).getArgumentos()).containsEntry("cursoId", "8"); // pula o curso ja em andamento
        assertThat(s.passo(5).getArgumentos()).containsEntry("data", "2026-12-15");
        assertThat(matriculas.criadas).isEmpty();
        assertThat(s.getStatus()).isEqualTo(SessaoAgente.Status.AGUARDANDO_APROVACAO);
    }

    @Test
    void soExecutaAEscritaDepoisDaAprovacao() {
        AgenteCoordenadorService servico = agente(new Llm(false, null));
        SessaoAgente s = servico.iniciarSessao(ANA, 1L, "mensageria", TUDO);

        servico.aprovar(ANA, s.getId(), 4);
        SessaoAgente depois = servico.rejeitar(ANA, s.getId(), 5);

        assertThat(matriculas.criadas).containsExactly(8L);
        assertThat(depois.passo(4).getStatus()).isEqualTo(StatusPasso.APROVADO_E_EXECUTADO);
        assertThat(depois.passo(5).getStatus()).isEqualTo(StatusPasso.REJEITADO);
        assertThat(repositorio.acompanhamentos).isEmpty();
        assertThat(depois.getStatus()).isEqualTo(SessaoAgente.Status.CONCLUIDA);
    }

    @Test
    void semConsentimentoAFerramentaFicaBloqueada() {
        SessaoAgente s = agente(new Llm(false, null)).iniciarSessao(ANA, 1L, "",
                Set.of(Escopo.LER_COMPETENCIA, Escopo.ESCREVER_ACOMPANHAMENTO));

        assertThat(s.getPassos()).filteredOn(p -> p.getFerramenta() == Ferramenta.RECOMENDAR_CURSOS_RAG)
                .singleElement().extracting(PassoPlano::getStatus).isEqualTo(StatusPasso.BLOQUEADO);
        assertThat(s.getPassos()).noneMatch(p -> p.getFerramenta() == Ferramenta.MATRICULAR_EM_CURSO);
        assertThat(s.getPassos()).filteredOn(PassoPlano::aguardandoAprovacao).singleElement()
                .extracting(PassoPlano::getFerramenta).isEqualTo(Ferramenta.AGENDAR_ACOMPANHAMENTO);
    }

    @Test
    void usaOPlanoDoLlmQuandoEleRespeitaAsRegras() {
        var plano = new PlanoDeAcoes("Ola! Preparei um plano para voce aprovar.", List.of(
                new PlanoDeAcoes.AcaoProposta("MATRICULAR_EM_CURSO", 8L, null, null, "proximo passo da trilha"),
                new PlanoDeAcoes.AcaoProposta("AGENDAR_ACOMPANHAMENTO", null, 90, "Concluir RabbitMQ em 30 dias", "ritmo")));

        SessaoAgente s = agente(new Llm(true, plano)).iniciarSessao(ANA, 1L, "mensageria", TUDO);

        assertThat(s.getModo()).isEqualTo(ModoGeracao.LLM);
        assertThat(s.getMensagem()).startsWith("Ola!");
        assertThat(s.passo(5).getArgumentos()).containsEntry("data", "2026-12-31"); // 90 dias limitado a 30
    }

    @Test
    void planoDoLlmComCursoInventadoEDescartado() {
        var plano = new PlanoDeAcoes("Faca o curso 999", List.of(
                new PlanoDeAcoes.AcaoProposta("MATRICULAR_EM_CURSO", 999L, null, null, "inventado"),
                new PlanoDeAcoes.AcaoProposta("APAGAR_TUDO", null, null, null, "ferramenta que nao existe")));

        SessaoAgente s = agente(new Llm(true, plano)).iniciarSessao(ANA, 1L, "mensageria", TUDO);

        assertThat(s.getModo()).isEqualTo(ModoGeracao.FALLBACK);
        assertThat(s.getPassos()).extracting(p -> p.getArgumentos().get("cursoId")).doesNotContain("999");
        assertThat(s.getPassos()).extracting(PassoPlano::getFerramenta).doesNotHaveDuplicates();
    }

    @Test
    void rnf03ColaboradorNaoAbreSessaoDeOutroColaborador() {
        assertThatThrownBy(() -> agente(new Llm(false, null)).iniciarSessao(ANA, 2L, "", TUDO))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void rnf03GestorConsultaMasNaoPropoeNemAprovaAlteracoes() {
        AgenteCoordenadorService servico = agente(new Llm(false, null));
        SessaoAgente s = servico.iniciarSessao(GESTOR, 1L, "mensageria", TUDO);

        assertThat(s.passo(1).getStatus()).isEqualTo(StatusPasso.EXECUTADO);
        assertThat(s.getPassos()).filteredOn(p -> p.getFerramenta().alteraDados())
                .allMatch(p -> p.getStatus() == StatusPasso.BLOQUEADO);
        assertThat(auditoria).anyMatch(r -> r.decisao().equals("NEGADA") && r.login().equals("gestor"));
    }

    @Test
    void rnf03SoODonoAprovaEToDaDecisaoVaiParaAAuditoria() {
        AgenteCoordenadorService servico = agente(new Llm(false, null));
        SessaoAgente s = servico.iniciarSessao(ANA, 1L, "mensageria", TUDO);
        Identidade outro = new Identidade("bruno", Identidade.Papel.COLABORADOR, 2L);

        assertThatThrownBy(() -> servico.aprovar(outro, s.getId(), 4)).isInstanceOf(AcessoNegadoException.class);
        servico.aprovar(ANA, s.getId(), 4);

        assertThat(matriculas.criadas).containsExactly(8L);
        assertThat(auditoria).extracting(RegistroAuditoria::decisao)
                .contains("PERMITIDA", "PRECISA_APROVACAO", "APROVADA_PELO_COLABORADOR");
    }
}
