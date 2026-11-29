package br.edu.evoluia.orientacao.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "acompanhamentos", indexes = @Index(name = "ix_acomp_colaborador", columnList = "colaboradorId"))
public class AcompanhamentoEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private Long colaboradorId;

    private LocalDate data;

    @Column(length = 400, nullable = false)
    private String meta;

    private UUID sessaoId;
    private Instant criadoEm;

    protected AcompanhamentoEntity() {
    }

    AcompanhamentoEntity(UUID id, Long colaboradorId, LocalDate data, String meta, UUID sessaoId, Instant criadoEm) {
        this.id = id;
        this.colaboradorId = colaboradorId;
        this.data = data;
        this.meta = meta;
        this.sessaoId = sessaoId;
        this.criadoEm = criadoEm;
    }

    UUID getId() { return id; }
    Long getColaboradorId() { return colaboradorId; }
    LocalDate getData() { return data; }
    String getMeta() { return meta; }
    UUID getSessaoId() { return sessaoId; }
    Instant getCriadoEm() { return criadoEm; }
}
