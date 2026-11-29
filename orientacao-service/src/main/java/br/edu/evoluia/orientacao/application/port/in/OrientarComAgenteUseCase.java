package br.edu.evoluia.orientacao.application.port.in;

import br.edu.evoluia.orientacao.domain.agente.Acompanhamento;
import br.edu.evoluia.orientacao.domain.agente.Escopo;
import br.edu.evoluia.orientacao.domain.agente.SessaoAgente;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Porta de entrada do RF04: agentes coordenam orientacao e acompanhamento, com autorizacao do usuario. */
public interface OrientarComAgenteUseCase {

    SessaoAgente iniciarSessao(Long colaboradorId, String objetivo, Set<Escopo> consentimentos);

    SessaoAgente buscar(UUID sessaoId);

    List<SessaoAgente> sessoesDoColaborador(Long colaboradorId);

    SessaoAgente aprovar(UUID sessaoId, int passo);

    SessaoAgente rejeitar(UUID sessaoId, int passo);

    List<Acompanhamento> acompanhamentos(Long colaboradorId);
}
