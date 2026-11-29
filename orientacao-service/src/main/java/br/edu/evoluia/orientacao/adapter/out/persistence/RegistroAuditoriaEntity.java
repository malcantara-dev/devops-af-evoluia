package br.edu.evoluia.orientacao.adapter.out.persistence;

import br.edu.evoluia.orientacao.domain.agente.Ferramenta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Trilha de auditoria so de insercao: nada aqui e alterado ou apagado pela aplicacao. */
@Entity
@Table(name = "auditoria_agentes", indexes = @Index(name = "ix_auditoria_quando", columnList = "quando"))
public class RegistroAuditoriaEntity {

    @Id
    private UUID id;
    private Instant quando;

    @Column(length = 80)
    private String login;

    @Column(length = 20)
    private String papel;

    private Long colaboradorId;
    private UUID sessaoId;

    @Enumerated(EnumType.STRING)
    @Column(length = 40)
    private Ferramenta ferramenta;

    @Column(length = 40)
    private String decisao;

    @Column(length = 400)
    private String motivo;

    protected RegistroAuditoriaEntity() {
    }

    RegistroAuditoriaEntity(UUID id, Instant quando, String login, String papel, Long colaboradorId, UUID sessaoId,
                            Ferramenta ferramenta, String decisao, String motivo) {
        this.id = id;
        this.quando = quando;
        this.login = login;
        this.papel = papel;
        this.colaboradorId = colaboradorId;
        this.sessaoId = sessaoId;
        this.ferramenta = ferramenta;
        this.decisao = decisao;
        this.motivo = motivo == null || motivo.length() <= 400 ? motivo : motivo.substring(0, 400);
    }

    UUID getId() { return id; }
    Instant getQuando() { return quando; }
    String getLogin() { return login; }
    String getPapel() { return papel; }
    Long getColaboradorId() { return colaboradorId; }
    UUID getSessaoId() { return sessaoId; }
    Ferramenta getFerramenta() { return ferramenta; }
    String getDecisao() { return decisao; }
    String getMotivo() { return motivo; }
}
