package br.edu.evoluia.orientacao.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** A sessao inteira (plano e passos) e guardada como JSON: o agregado muda junto, entao fica junto. */
@Entity
@Table(name = "sessoes_agente", indexes = @Index(name = "ix_sessao_colaborador", columnList = "colaboradorId"))
public class SessaoAgenteEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private Long colaboradorId;

    private Instant criadaEm;

    @Lob
    @Column(nullable = false)
    private String json;

    protected SessaoAgenteEntity() {
    }

    SessaoAgenteEntity(UUID id, Long colaboradorId, Instant criadaEm, String json) {
        this.id = id;
        this.colaboradorId = colaboradorId;
        this.criadaEm = criadaEm;
        this.json = json;
    }

    String getJson() { return json; }
    void setJson(String json) { this.json = json; }
}
