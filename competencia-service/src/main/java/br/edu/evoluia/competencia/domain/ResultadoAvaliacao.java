package br.edu.evoluia.competencia.domain;

import java.time.Instant;

/** Uma avaliacao ja classificada, como fica guardada no historico do colaborador. */
public record ResultadoAvaliacao(
        Long id,
        Long colaboradorId,
        AvaliacaoCompetencia avaliacao,
        Classificacao classificacao,
        Instant avaliadoEm,
        long latenciaMs) {
}
