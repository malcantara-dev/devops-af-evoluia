package br.edu.evoluia.orientacao.domain.agente;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Check-in de acompanhamento agendado depois que o colaborador aprovou a proposta do agente. */
public record Acompanhamento(UUID id, Long colaboradorId, LocalDate data, String meta, UUID sessaoId,
                             Instant criadoEm) {

    public Acompanhamento {
        if (meta == null || meta.isBlank()) {
            throw new IllegalArgumentException("Todo acompanhamento precisa de uma meta");
        }
    }
}
