package br.edu.evoluia.orientacao.domain.agente;

import java.time.Instant;
import java.util.UUID;

/** Trilha de auditoria: toda decisao sobre ferramenta de agente (permitida, negada, aprovada...). */
public record RegistroAuditoria(
        UUID id,
        Instant quando,
        String login,
        String papel,
        Long colaboradorId,
        UUID sessaoId,
        Ferramenta ferramenta,
        String decisao,
        String motivo) {
}
