package br.edu.evoluia.orientacao.application.port.out;

import br.edu.evoluia.orientacao.domain.agente.Acompanhamento;
import br.edu.evoluia.orientacao.domain.agente.SessaoAgente;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SessaoAgenteRepositorioPort {

    SessaoAgente salvar(SessaoAgente sessao);

    Optional<SessaoAgente> buscar(UUID id);

    List<SessaoAgente> listarPorColaborador(Long colaboradorId);

    Acompanhamento salvarAcompanhamento(Acompanhamento acompanhamento);

    List<Acompanhamento> acompanhamentosDoColaborador(Long colaboradorId);
}
