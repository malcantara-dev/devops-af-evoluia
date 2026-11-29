package br.edu.evoluia.orientacao.application.service;

import br.edu.evoluia.orientacao.application.port.in.OrientarComAgenteUseCase;
import br.edu.evoluia.orientacao.application.port.in.RecomendarCursosUseCase;
import br.edu.evoluia.orientacao.application.port.out.GeradorDeTextoPort;
import br.edu.evoluia.orientacao.application.port.out.MatriculasPort;
import br.edu.evoluia.orientacao.application.port.out.MatriculasPort.MatriculaAtual;
import br.edu.evoluia.orientacao.application.port.out.NivelCompetenciaPort;
import br.edu.evoluia.orientacao.application.port.out.SessaoAgenteRepositorioPort;
import br.edu.evoluia.orientacao.application.seguranca.GuardiaoDeFerramentas;
import br.edu.evoluia.orientacao.application.seguranca.Identidade;
import br.edu.evoluia.orientacao.application.service.PoliticaDeConsentimento.Decisao;
import br.edu.evoluia.orientacao.domain.CursoRecomendado;
import br.edu.evoluia.orientacao.domain.ModoGeracao;
import br.edu.evoluia.orientacao.domain.Recomendacao;
import br.edu.evoluia.orientacao.domain.agente.Acompanhamento;
import br.edu.evoluia.orientacao.domain.agente.Escopo;
import br.edu.evoluia.orientacao.domain.agente.Ferramenta;
import br.edu.evoluia.orientacao.domain.agente.PassoPlano;
import br.edu.evoluia.orientacao.domain.agente.SessaoAgente;
import br.edu.evoluia.orientacao.domain.agente.StatusPasso;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Agente coordenador do RF04. Coordena tres agentes especializados:
 * DIAGNOSTICO (nivel e matriculas), RECOMENDACAO (RAG) e ACOMPANHAMENTO (acoes e check-ins).
 * Padrao "planejar -> autorizar -> executar": o LLM so propoe as acoes; a politica decide;
 * leituras rodam com consentimento e escritas so depois da aprovacao do colaborador.
 */
public class AgenteCoordenadorService implements OrientarComAgenteUseCase {

    static final int DIAS_PADRAO_CHECKIN = 14;
    static final int MAXIMO_EM_ANDAMENTO = 3;

    /** Formato que o agente de acompanhamento pede ao LLM. */
    public record PlanoDeAcoes(String mensagemAoColaborador, List<AcaoProposta> acoes) {
        public record AcaoProposta(String ferramenta, Long cursoId, Integer diasAteCheckin, String meta,
                                   String justificativa) {
        }
    }

    private final NivelCompetenciaPort niveis;
    private final MatriculasPort matriculas;
    private final RecomendarCursosUseCase rag;
    private final GeradorDeTextoPort llm;
    private final SessaoAgenteRepositorioPort repositorio;
    private final GuardiaoDeFerramentas guardiao;
    private final Clock relogio;

    public AgenteCoordenadorService(NivelCompetenciaPort niveis, MatriculasPort matriculas, RecomendarCursosUseCase rag,
                                    GeradorDeTextoPort llm, SessaoAgenteRepositorioPort repositorio,
                                    GuardiaoDeFerramentas guardiao, Clock relogio) {
        this.niveis = niveis;
        this.matriculas = matriculas;
        this.rag = rag;
        this.llm = llm;
        this.repositorio = repositorio;
        this.guardiao = guardiao;
        this.relogio = relogio;
    }

    @Override
    public SessaoAgente iniciarSessao(Identidade quem, Long colaboradorId, String objetivo, Set<Escopo> consentimentos) {
        quem.exigirAcessoAo(colaboradorId);
        SessaoAgente sessao = SessaoAgente.iniciar(colaboradorId, objetivo, consentimentos, relogio.instant());

        // Agente de DIAGNOSTICO
        String nivel = ler(quem, sessao, Ferramenta.CONSULTAR_NIVEL_COMPETENCIA, Map.of(),
                "Entender o ponto de partida do colaborador",
                () -> niveis.nivelAtual(colaboradorId).orElse("NAO_AVALIADO"), n -> "Nível atual: " + n);
        List<MatriculaAtual> atuais = ler(quem, sessao, Ferramenta.CONSULTAR_MATRICULAS, Map.of(),
                "Evitar recomendar o que já está em andamento",
                () -> matriculas.listar(colaboradorId), m -> m.size() + " matrícula(s) encontrada(s)");

        // Agente de RECOMENDACAO
        Recomendacao recomendacao = ler(quem, sessao, Ferramenta.RECOMENDAR_CURSOS_RAG, Map.of("objetivo", sessao.getObjetivo()),
                "Buscar nos documentos institucionais o que estudar",
                () -> rag.recomendar(colaboradorId, sessao.getObjetivo()),
                r -> r.cursos().stream().map(CursoRecomendado::titulo).collect(Collectors.joining("; ", "Recomendados: ", "")));

        // Agente de ACOMPANHAMENTO
        List<CursoRecomendado> candidatos = candidatos(recomendacao, atuais);
        PlanoDeAcoes plano = llm.disponivel()
                ? llm.gerar(PromptsDeOrientacao.SISTEMA_AGENTE,
                        PromptsDeOrientacao.pedidoDePlano(sessao.getObjetivo(), nivel, atuais, candidatos),
                        PlanoDeAcoes.class).orElse(null)
                : null;
        List<PlanoDeAcoes.AcaoProposta> acoes = validar(plano, candidatos, atuais);
        boolean llmPropos = plano != null && plano.acoes() != null && !plano.acoes().isEmpty();
        if (llmPropos && acoes.isEmpty()) {
            plano = null; // tudo que o LLM propos era invalido: descarta e usa o plano padrao
        }
        ModoGeracao modo = plano == null ? ModoGeracao.FALLBACK : ModoGeracao.LLM;
        if (plano == null) {
            acoes = acoesPadrao(candidatos, atuais);
        }
        acoes.forEach(acao -> propor(quem, sessao, acao, candidatos));

        String mensagem = plano != null && plano.mensagemAoColaborador() != null
                ? plano.mensagemAoColaborador()
                : mensagemPadrao(nivel, candidatos, sessao);
        sessao.concluirPlanejamento(mensagem, modo);
        return repositorio.salvar(sessao);
    }

    @Override
    public SessaoAgente buscar(Identidade quem, UUID sessaoId) {
        SessaoAgente sessao = repositorio.buscar(sessaoId)
                .orElseThrow(() -> new IllegalArgumentException("Sessao do agente nao encontrada"));
        quem.exigirAcessoAo(sessao.getColaboradorId());
        return sessao;
    }

    @Override
    public List<SessaoAgente> sessoesDoColaborador(Identidade quem, Long colaboradorId) {
        quem.exigirAcessoAo(colaboradorId);
        return repositorio.listarPorColaborador(colaboradorId);
    }

    @Override
    public SessaoAgente aprovar(Identidade quem, UUID sessaoId, int numeroPasso) {
        SessaoAgente sessao = buscar(quem, sessaoId);
        PassoPlano passo = sessao.passo(numeroPasso);
        guardiao.exigirDonoParaDecidir(quem, sessao, passo.getFerramenta());
        if (!passo.aguardandoAprovacao()) {
            throw new IllegalStateException("O passo " + numeroPasso + " nao esta aguardando aprovacao");
        }
        try {
            String resultado = executarEscrita(sessao, passo);
            sessao.decidir(numeroPasso, StatusPasso.APROVADO_E_EXECUTADO, resultado);
            guardiao.registrarDecisaoHumana(quem, sessao, passo.getFerramenta(), "APROVADA_PELO_COLABORADOR", resultado);
        } catch (RuntimeException e) {
            sessao.decidir(numeroPasso, StatusPasso.FALHOU, "Falha ao executar: " + e.getMessage());
            guardiao.registrarDecisaoHumana(quem, sessao, passo.getFerramenta(), "FALHOU", e.getMessage());
        }
        return repositorio.salvar(sessao);
    }

    @Override
    public SessaoAgente rejeitar(Identidade quem, UUID sessaoId, int numeroPasso) {
        SessaoAgente sessao = buscar(quem, sessaoId);
        PassoPlano passo = sessao.passo(numeroPasso);
        guardiao.exigirDonoParaDecidir(quem, sessao, passo.getFerramenta());
        sessao.decidir(numeroPasso, StatusPasso.REJEITADO, "Rejeitado pelo colaborador; nada foi alterado");
        guardiao.registrarDecisaoHumana(quem, sessao, passo.getFerramenta(), "REJEITADA_PELO_COLABORADOR",
                "Nada foi alterado");
        return repositorio.salvar(sessao);
    }

    @Override
    public List<Acompanhamento> acompanhamentos(Identidade quem, Long colaboradorId) {
        quem.exigirAcessoAo(colaboradorId);
        return repositorio.acompanhamentosDoColaborador(colaboradorId);
    }

    /** Executa uma ferramenta de leitura se a politica permitir; registra o passo de qualquer forma. */
    private <T> T ler(Identidade quem, SessaoAgente sessao, Ferramenta ferramenta, Map<String, String> argumentos,
                      String justificativa, Supplier<T> chamada, Function<T, String> resumo) {
        PoliticaDeConsentimento.Resultado decisao = guardiao.avaliar(quem, sessao, ferramenta);
        if (decisao.decisao() != Decisao.PERMITIDA) {
            sessao.registrar(ferramenta, argumentos, justificativa, StatusPasso.BLOQUEADO, decisao.motivo());
            return null;
        }
        try {
            T valor = chamada.get();
            sessao.registrar(ferramenta, argumentos, justificativa, StatusPasso.EXECUTADO, resumo.apply(valor));
            return valor;
        } catch (RuntimeException e) {
            sessao.registrar(ferramenta, argumentos, justificativa, StatusPasso.FALHOU, e.getMessage());
            return null;
        }
    }

    private void propor(Identidade quem, SessaoAgente sessao, PlanoDeAcoes.AcaoProposta acao,
                        List<CursoRecomendado> candidatos) {
        Ferramenta ferramenta = Ferramenta.valueOf(acao.ferramenta());
        Map<String, String> argumentos = new LinkedHashMap<>();
        if (ferramenta == Ferramenta.MATRICULAR_EM_CURSO) {
            argumentos.put("cursoId", String.valueOf(acao.cursoId()));
            candidatos.stream().filter(c -> c.cursoId().equals(acao.cursoId())).findFirst()
                    .ifPresent(c -> argumentos.put("cursoTitulo", c.titulo()));
        } else {
            int dias = acao.diasAteCheckin() == null ? DIAS_PADRAO_CHECKIN : acao.diasAteCheckin();
            argumentos.put("data", LocalDate.now(relogio).plusDays(dias).toString());
            argumentos.put("meta", acao.meta());
        }
        PoliticaDeConsentimento.Resultado decisao = guardiao.avaliar(quem, sessao, ferramenta);
        StatusPasso status = decisao.decisao() == Decisao.NEGADA ? StatusPasso.BLOQUEADO : StatusPasso.AGUARDANDO_APROVACAO;
        sessao.registrar(ferramenta, argumentos, acao.justificativa(), status, decisao.motivo());
    }

    private String executarEscrita(SessaoAgente sessao, PassoPlano passo) {
        if (!sessao.autorizou(passo.getFerramenta().escopo())) {
            throw new IllegalStateException("Sem consentimento para esta acao");
        }
        return switch (passo.getFerramenta()) {
            case MATRICULAR_EM_CURSO -> {
                MatriculaAtual m = matriculas.matricular(sessao.getColaboradorId(),
                        Long.valueOf(passo.getArgumentos().get("cursoId")));
                yield "Matrícula #" + m.id() + " criada em " + m.cursoTitulo();
            }
            case AGENDAR_ACOMPANHAMENTO -> {
                Acompanhamento a = repositorio.salvarAcompanhamento(new Acompanhamento(UUID.randomUUID(),
                        sessao.getColaboradorId(), LocalDate.parse(passo.getArgumentos().get("data")),
                        passo.getArgumentos().get("meta"), sessao.getId(), relogio.instant()));
                yield "Check-in agendado para " + a.data();
            }
            default -> throw new IllegalStateException("Ferramenta nao executa escrita: " + passo.getFerramenta());
        };
    }

    private List<CursoRecomendado> candidatos(Recomendacao recomendacao, List<MatriculaAtual> atuais) {
        if (recomendacao == null) {
            return List.of();
        }
        Set<String> jaFeitos = atuais == null ? Set.of()
                : atuais.stream().map(MatriculaAtual::cursoTitulo).collect(Collectors.toSet());
        return recomendacao.cursos().stream().filter(c -> !jaFeitos.contains(c.titulo())).toList();
    }

    /** O LLM propoe, mas so passa o que e valido: ferramenta de escrita, curso candidato e prazo razoavel. */
    private List<PlanoDeAcoes.AcaoProposta> validar(PlanoDeAcoes plano, List<CursoRecomendado> candidatos,
                                                    List<MatriculaAtual> atuais) {
        if (plano == null || plano.acoes() == null) {
            return List.of();
        }
        List<PlanoDeAcoes.AcaoProposta> validas = new ArrayList<>();
        boolean temMatricula = false;
        boolean temCheckin = false;
        for (PlanoDeAcoes.AcaoProposta acao : plano.acoes()) {
            if (acao == null || acao.ferramenta() == null) {
                continue;
            }
            if ("MATRICULAR_EM_CURSO".equals(acao.ferramenta()) && !temMatricula && podeMatricular(atuais)
                    && candidatos.stream().anyMatch(c -> c.cursoId().equals(acao.cursoId()))) {
                validas.add(acao);
                temMatricula = true;
            } else if ("AGENDAR_ACOMPANHAMENTO".equals(acao.ferramenta()) && !temCheckin
                    && acao.meta() != null && !acao.meta().isBlank()) {
                int dias = acao.diasAteCheckin() == null ? DIAS_PADRAO_CHECKIN
                        : Math.max(7, Math.min(30, acao.diasAteCheckin()));
                validas.add(new PlanoDeAcoes.AcaoProposta(acao.ferramenta(), null, dias, acao.meta(), acao.justificativa()));
                temCheckin = true;
            }
        }
        return validas;
    }

    private List<PlanoDeAcoes.AcaoProposta> acoesPadrao(List<CursoRecomendado> candidatos, List<MatriculaAtual> atuais) {
        List<PlanoDeAcoes.AcaoProposta> acoes = new ArrayList<>();
        Optional<CursoRecomendado> primeiro = candidatos.stream().findFirst();
        if (primeiro.isPresent() && podeMatricular(atuais)) {
            acoes.add(new PlanoDeAcoes.AcaoProposta("MATRICULAR_EM_CURSO", primeiro.get().cursoId(), null, null,
                    "Primeiro curso recomendado pelos documentos institucionais"));
        }
        String meta = primeiro.map(c -> "Concluir " + c.titulo() + " em 30 dias, estudando 4 horas por semana")
                .orElse("Refazer a avaliação de competências e definir a trilha do semestre");
        acoes.add(new PlanoDeAcoes.AcaoProposta("AGENDAR_ACOMPANHAMENTO", null, DIAS_PADRAO_CHECKIN, meta,
                "O guia de acompanhamento prevê check-in a cada 14 dias"));
        return acoes;
    }

    private boolean podeMatricular(List<MatriculaAtual> atuais) {
        long emAndamento = atuais == null ? 0 : atuais.stream().filter(m -> !"CONCLUIDA".equals(m.status())).count();
        return emAndamento < MAXIMO_EM_ANDAMENTO;
    }

    private String mensagemPadrao(String nivel, List<CursoRecomendado> candidatos, SessaoAgente sessao) {
        long pendentes = sessao.getPassos().stream().filter(PassoPlano::aguardandoAprovacao).count();
        String cursos = candidatos.isEmpty() ? "nenhum curso novo"
                : candidatos.stream().map(CursoRecomendado::titulo).collect(Collectors.joining(", "));
        return "Nível considerado: " + (nivel == null ? "não consultado" : nivel) + ". Pelos documentos institucionais, "
                + "o caminho indicado é: " + cursos + ". Preparei " + pendentes
                + " ação(ões) que só acontecem se você aprovar.";
    }
}
