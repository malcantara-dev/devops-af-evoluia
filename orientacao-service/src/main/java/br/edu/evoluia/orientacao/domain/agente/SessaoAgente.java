package br.edu.evoluia.orientacao.domain.agente;

import br.edu.evoluia.orientacao.domain.ModoGeracao;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Uma sessao de orientacao conduzida pelo agente coordenador. Guarda o consentimento dado pelo
 * colaborador e o plano executado. Regra central do RF04: o agente nunca altera dados sozinho;
 * acoes de escrita ficam AGUARDANDO_APROVACAO ate o proprio colaborador decidir.
 */
public class SessaoAgente {

    public enum Status { AGUARDANDO_APROVACAO, CONCLUIDA }

    private final UUID id;
    private final Long colaboradorId;
    private final String objetivo;
    private final Set<Escopo> consentimentos;
    private final Instant criadaEm;
    private final List<PassoPlano> passos = new ArrayList<>();
    private String mensagem;
    private ModoGeracao modo;

    public SessaoAgente(UUID id, Long colaboradorId, String objetivo, Set<Escopo> consentimentos, Instant criadaEm,
                        String mensagem, ModoGeracao modo, List<PassoPlano> passos) {
        this.id = id;
        this.colaboradorId = colaboradorId;
        this.objetivo = objetivo;
        this.consentimentos = consentimentos.isEmpty() ? EnumSet.noneOf(Escopo.class) : EnumSet.copyOf(consentimentos);
        this.criadaEm = criadaEm;
        this.mensagem = mensagem;
        this.modo = modo;
        this.passos.addAll(passos);
    }

    public static SessaoAgente iniciar(Long colaboradorId, String objetivo, Set<Escopo> consentimentos, Instant agora) {
        if (colaboradorId == null || colaboradorId <= 0) {
            throw new IllegalArgumentException("colaboradorId e obrigatorio");
        }
        return new SessaoAgente(UUID.randomUUID(), colaboradorId, objetivo == null ? "" : objetivo.strip(),
                consentimentos, agora, null, ModoGeracao.FALLBACK, List.of());
    }

    public boolean autorizou(Escopo escopo) {
        return consentimentos.contains(escopo);
    }

    public PassoPlano registrar(Ferramenta ferramenta, Map<String, String> argumentos, String justificativa,
                                StatusPasso status, String resultado) {
        PassoPlano passo = new PassoPlano(passos.size() + 1, ferramenta, argumentos, justificativa, status, resultado);
        passos.add(passo);
        return passo;
    }

    public PassoPlano passo(int numero) {
        return passos.stream().filter(p -> p.getNumero() == numero).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Passo " + numero + " nao existe nesta sessao"));
    }

    /** Decisao humana sobre uma acao pendente. So acoes AGUARDANDO_APROVACAO podem ser decididas. */
    public void decidir(int numero, StatusPasso decisao, String resultado) {
        PassoPlano passo = passo(numero);
        if (!passo.aguardandoAprovacao()) {
            throw new IllegalStateException("O passo " + numero + " nao esta aguardando aprovacao");
        }
        if (decisao != StatusPasso.APROVADO_E_EXECUTADO && decisao != StatusPasso.REJEITADO
                && decisao != StatusPasso.FALHOU) {
            throw new IllegalArgumentException("Decisao invalida: " + decisao);
        }
        passo.concluir(decisao, resultado);
    }

    public void concluirPlanejamento(String mensagemAoColaborador, ModoGeracao modoUsado) {
        this.mensagem = mensagemAoColaborador;
        this.modo = modoUsado;
    }

    public Status getStatus() {
        return passos.stream().anyMatch(PassoPlano::aguardandoAprovacao) ? Status.AGUARDANDO_APROVACAO : Status.CONCLUIDA;
    }

    public UUID getId() { return id; }
    public Long getColaboradorId() { return colaboradorId; }
    public String getObjetivo() { return objetivo; }
    public Set<Escopo> getConsentimentos() { return Set.copyOf(consentimentos); }
    public Instant getCriadaEm() { return criadaEm; }
    public List<PassoPlano> getPassos() { return List.copyOf(passos); }
    public String getMensagem() { return mensagem; }
    public ModoGeracao getModo() { return modo; }
}
