package br.edu.evoluia.competencia.adapter.out.persistence;

import br.edu.evoluia.competencia.domain.StatusTreinamento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "solicitacoes_treinamento", indexes = @Index(name = "ix_treino_status", columnList = "status"))
public class SolicitacaoTreinamentoEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 80)
    private String solicitante;

    @Column(length = 300)
    private String motivo;

    private int semente;
    private Instant criadaEm;
    private Instant atualizadaEm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusTreinamento status;

    private int tentativasDePublicacao;

    protected SolicitacaoTreinamentoEntity() {
    }

    SolicitacaoTreinamentoEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() { return id; }
    public String getSolicitante() { return solicitante; }
    public void setSolicitante(String solicitante) { this.solicitante = solicitante; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public int getSemente() { return semente; }
    public void setSemente(int semente) { this.semente = semente; }
    public Instant getCriadaEm() { return criadaEm; }
    public void setCriadaEm(Instant criadaEm) { this.criadaEm = criadaEm; }
    public Instant getAtualizadaEm() { return atualizadaEm; }
    public void setAtualizadaEm(Instant atualizadaEm) { this.atualizadaEm = atualizadaEm; }
    public StatusTreinamento getStatus() { return status; }
    public void setStatus(StatusTreinamento status) { this.status = status; }
    public int getTentativasDePublicacao() { return tentativasDePublicacao; }
    public void setTentativasDePublicacao(int v) { this.tentativasDePublicacao = v; }
}
