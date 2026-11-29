package br.edu.evoluia.competencia.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Pedido de (re)treinamento do modelo de ML. A solicitacao e aceita e gravada antes de qualquer
 * contato com o broker ou com o ML: e isso que permite continuar aceitando pedidos quando o
 * servico de ML esta fora do ar (RNF02). Depois ela acompanha o andamento do treino (RF05).
 */
public class SolicitacaoTreinamento {

    private final UUID id;
    private final String solicitante;
    private final String motivo;
    private final int semente;
    private final Instant criadaEm;
    private StatusTreinamento status;
    private Instant atualizadaEm;
    private int tentativasDePublicacao;
    private int progresso;
    private String etapaAtual;
    private String versaoModelo;
    private Double acuracia;
    private Double f1Macro;
    private String mensagem;
    private final List<EventoTreinamento> historico = new ArrayList<>();

    public SolicitacaoTreinamento(UUID id, String solicitante, String motivo, int semente, Instant criadaEm,
                                  StatusTreinamento status, Instant atualizadaEm, int tentativasDePublicacao) {
        this.id = id;
        this.solicitante = solicitante;
        this.motivo = motivo;
        this.semente = semente;
        this.criadaEm = criadaEm;
        this.status = status;
        this.atualizadaEm = atualizadaEm;
        this.tentativasDePublicacao = tentativasDePublicacao;
    }

    public static SolicitacaoTreinamento nova(String solicitante, String motivo, int semente, Instant agora) {
        if (solicitante == null || solicitante.isBlank()) {
            throw new IllegalArgumentException("solicitante e obrigatorio");
        }
        return new SolicitacaoTreinamento(UUID.randomUUID(), solicitante, motivo == null ? "" : motivo.strip(),
                semente, agora, StatusTreinamento.RECEBIDA, agora, 0);
    }

    /** Usado pelo adapter de persistencia para remontar o andamento gravado. */
    public void restaurarAndamento(int progresso, String etapaAtual, String versaoModelo, Double acuracia,
                                   Double f1Macro, String mensagem, List<EventoTreinamento> historico) {
        this.progresso = progresso;
        this.etapaAtual = etapaAtual;
        this.versaoModelo = versaoModelo;
        this.acuracia = acuracia;
        this.f1Macro = f1Macro;
        this.mensagem = mensagem;
        this.historico.clear();
        this.historico.addAll(historico);
    }

    public boolean aguardandoPublicacao() {
        return status == StatusTreinamento.RECEBIDA;
    }

    public void registrarTentativaDePublicacao(Instant agora) {
        tentativasDePublicacao++;
        atualizadaEm = agora;
    }

    public void marcarNaFila(Instant agora) {
        if (status != StatusTreinamento.RECEBIDA) {
            // O worker pode ter respondido antes de gravarmos NA_FILA: nao voltamos o status.
            return;
        }
        status = StatusTreinamento.NA_FILA;
        atualizadaEm = agora;
    }

    /**
     * Aplica um evento do worker. As mensagens podem chegar repetidas ou fora de ordem (entrega
     * at-least-once), entao: estado final nao muda mais e o progresso nunca anda para tras.
     * Devolve false quando o evento foi ignorado.
     */
    public boolean aplicar(EventoTreinamento evento) {
        if (status.terminal() || evento.status() == null) {
            return false;
        }
        boolean final_ = evento.status().terminal();
        if (!final_ && evento.progresso() < progresso) {
            return false;
        }
        status = evento.status();
        progresso = evento.status() == StatusTreinamento.CONCLUIDA ? 100 : Math.max(progresso, evento.progresso());
        etapaAtual = evento.etapa();
        if (evento.versaoModelo() != null) {
            versaoModelo = evento.versaoModelo();
        }
        if (evento.acuracia() != null) {
            acuracia = evento.acuracia();
        }
        if (evento.f1Macro() != null) {
            f1Macro = evento.f1Macro();
        }
        if (evento.mensagem() != null) {
            mensagem = evento.mensagem();
        }
        atualizadaEm = evento.ocorridoEm() != null ? evento.ocorridoEm() : atualizadaEm;
        historico.add(evento);
        return true;
    }

    public UUID getId() { return id; }
    public String getSolicitante() { return solicitante; }
    public String getMotivo() { return motivo; }
    public int getSemente() { return semente; }
    public Instant getCriadaEm() { return criadaEm; }
    public StatusTreinamento getStatus() { return status; }
    public Instant getAtualizadaEm() { return atualizadaEm; }
    public int getTentativasDePublicacao() { return tentativasDePublicacao; }
    public int getProgresso() { return progresso; }
    public String getEtapaAtual() { return etapaAtual; }
    public String getVersaoModelo() { return versaoModelo; }
    public Double getAcuracia() { return acuracia; }
    public Double getF1Macro() { return f1Macro; }
    public String getMensagem() { return mensagem; }
    public List<EventoTreinamento> getHistorico() { return List.copyOf(historico); }
}
