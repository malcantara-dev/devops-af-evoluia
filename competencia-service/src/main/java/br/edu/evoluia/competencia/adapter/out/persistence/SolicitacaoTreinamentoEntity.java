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
    private int progresso;

    @Column(length = 120)
    private String etapaAtual;

    @Column(length = 40)
    private String versaoModelo;

    private Double acuracia;
    private Double f1Macro;

    @Column(length = 500)
    private String mensagem;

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
    public int getProgresso() { return progresso; }
    public void setProgresso(int progresso) { this.progresso = progresso; }
    public String getEtapaAtual() { return etapaAtual; }
    public void setEtapaAtual(String etapaAtual) { this.etapaAtual = etapaAtual; }
    public String getVersaoModelo() { return versaoModelo; }
    public void setVersaoModelo(String versaoModelo) { this.versaoModelo = versaoModelo; }
    public Double getAcuracia() { return acuracia; }
    public void setAcuracia(Double acuracia) { this.acuracia = acuracia; }
    public Double getF1Macro() { return f1Macro; }
    public void setF1Macro(Double f1Macro) { this.f1Macro = f1Macro; }
    public String getMensagem() { return mensagem; }
    public void setMensagem(String mensagem) { this.mensagem = mensagem; }
}
