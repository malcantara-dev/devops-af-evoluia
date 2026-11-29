package br.edu.evoluia.competencia.adapter.out.persistence;

import br.edu.evoluia.competencia.domain.StatusTreinamento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Linha do tempo do treinamento: cada evento recebido do worker vira uma linha. */
@Entity
@Table(name = "eventos_treinamento", indexes = @Index(name = "ix_evento_solicitacao", columnList = "solicitacaoId"))
public class EventoTreinamentoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private UUID solicitacaoId;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private StatusTreinamento status;

    private int progresso;

    @Column(length = 120)
    private String etapa;

    @Column(length = 40)
    private String versaoModelo;

    private Double acuracia;
    private Double f1Macro;

    @Column(length = 500)
    private String mensagem;

    private Instant ocorridoEm;

    protected EventoTreinamentoEntity() {
    }

    EventoTreinamentoEntity(UUID solicitacaoId, StatusTreinamento status, int progresso, String etapa,
                            String versaoModelo, Double acuracia, Double f1Macro, String mensagem, Instant ocorridoEm) {
        this.solicitacaoId = solicitacaoId;
        this.status = status;
        this.progresso = progresso;
        this.etapa = etapa;
        this.versaoModelo = versaoModelo;
        this.acuracia = acuracia;
        this.f1Macro = f1Macro;
        this.mensagem = mensagem;
        this.ocorridoEm = ocorridoEm;
    }

    public UUID getSolicitacaoId() { return solicitacaoId; }
    public StatusTreinamento getStatus() { return status; }
    public int getProgresso() { return progresso; }
    public String getEtapa() { return etapa; }
    public String getVersaoModelo() { return versaoModelo; }
    public Double getAcuracia() { return acuracia; }
    public Double getF1Macro() { return f1Macro; }
    public String getMensagem() { return mensagem; }
    public Instant getOcorridoEm() { return ocorridoEm; }
}
