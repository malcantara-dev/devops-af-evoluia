package br.edu.evoluia.competencia.adapter.in.web;

import br.edu.evoluia.competencia.domain.AvaliacaoCompetencia;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AvaliacaoRequest(
        @NotNull Long colaboradorId,
        @NotNull @Min(0) @Max(600) Integer mesesExperiencia,
        @NotNull @Min(0) @Max(200) Integer cursosConcluidos,
        @NotNull @Min(0) @Max(10) Double mediaAvaliacoes,
        @NotNull @Min(0) @Max(80) Integer horasEstudoSemana,
        @NotNull @Min(0) @Max(100) Integer notaTesteTecnico,
        @NotNull Boolean conheceRest,
        @NotNull Boolean conheceBancoDados) {

    AvaliacaoCompetencia paraDominio() {
        return new AvaliacaoCompetencia(mesesExperiencia, cursosConcluidos, mediaAvaliacoes, horasEstudoSemana,
                notaTesteTecnico, conheceRest, conheceBancoDados);
    }
}
