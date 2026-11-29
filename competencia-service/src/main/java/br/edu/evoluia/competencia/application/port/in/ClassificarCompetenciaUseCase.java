package br.edu.evoluia.competencia.application.port.in;

import br.edu.evoluia.competencia.domain.AvaliacaoCompetencia;
import br.edu.evoluia.competencia.domain.ResultadoAvaliacao;

import java.util.List;
import java.util.Optional;

/** Porta de entrada do RF02: classificar e consultar o nivel de competencia do colaborador. */
public interface ClassificarCompetenciaUseCase {

    ResultadoAvaliacao classificar(Long colaboradorId, AvaliacaoCompetencia avaliacao);

    List<ResultadoAvaliacao> historico(Long colaboradorId);

    Optional<ResultadoAvaliacao> nivelAtual(Long colaboradorId);
}
