package br.edu.evoluia.orientacao.application.port.out;

import java.util.Optional;

/** Nivel de competencia atual do colaborador (dono dos dados: competencia-service, RF02). */
public interface NivelCompetenciaPort {

    Optional<String> nivelAtual(Long colaboradorId);
}
