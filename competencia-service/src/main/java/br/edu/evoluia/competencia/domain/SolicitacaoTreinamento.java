package br.edu.evoluia.competencia.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Pedido de (re)treinamento do modelo de ML. A solicitacao e aceita e gravada antes de qualquer
 * contato com o broker ou com o ML: e isso que permite continuar aceitando pedidos quando o
 * servico de ML esta fora do ar (RNF02).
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

    public boolean aguardandoPublicacao() {
        return status == StatusTreinamento.RECEBIDA;
    }

    public void registrarTentativaDePublicacao(Instant agora) {
        tentativasDePublicacao++;
        atualizadaEm = agora;
    }

    public void marcarNaFila(Instant agora) {
        if (status != StatusTreinamento.RECEBIDA) {
            throw new IllegalStateException("So uma solicitacao RECEBIDA pode ir para a fila");
        }
        status = StatusTreinamento.NA_FILA;
        atualizadaEm = agora;
    }

    public UUID getId() { return id; }
    public String getSolicitante() { return solicitante; }
    public String getMotivo() { return motivo; }
    public int getSemente() { return semente; }
    public Instant getCriadaEm() { return criadaEm; }
    public StatusTreinamento getStatus() { return status; }
    public Instant getAtualizadaEm() { return atualizadaEm; }
    public int getTentativasDePublicacao() { return tentativasDePublicacao; }
}
