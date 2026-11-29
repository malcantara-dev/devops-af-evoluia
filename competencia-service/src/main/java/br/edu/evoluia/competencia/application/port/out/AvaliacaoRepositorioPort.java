package br.edu.evoluia.competencia.application.port.out;

import br.edu.evoluia.competencia.domain.ResultadoAvaliacao;

import java.util.List;
import java.util.Optional;

public interface AvaliacaoRepositorioPort {

    ResultadoAvaliacao salvar(ResultadoAvaliacao resultado);

    List<ResultadoAvaliacao> listarPorColaborador(Long colaboradorId);

    Optional<ResultadoAvaliacao> ultimaDoColaborador(Long colaboradorId);
}
