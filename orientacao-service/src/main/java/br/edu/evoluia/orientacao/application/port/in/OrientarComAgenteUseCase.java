package br.edu.evoluia.orientacao.application.port.in;

import br.edu.evoluia.orientacao.application.seguranca.Identidade;
import br.edu.evoluia.orientacao.domain.agente.Acompanhamento;
import br.edu.evoluia.orientacao.domain.agente.Escopo;
import br.edu.evoluia.orientacao.domain.agente.SessaoAgente;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Porta de entrada do RF04: agentes coordenam orientacao e acompanhamento, com autorizacao do usuario. */
public interface OrientarComAgenteUseCase {

    SessaoAgente iniciarSessao(Identidade quem, Long colaboradorId, String objetivo, Set<Escopo> consentimentos);

    SessaoAgente buscar(Identidade quem, UUID sessaoId);

    List<SessaoAgente> sessoesDoColaborador(Identidade quem, Long colaboradorId);

    SessaoAgente aprovar(Identidade quem, UUID sessaoId, int passo);

    SessaoAgente rejeitar(Identidade quem, UUID sessaoId, int passo);

    List<Acompanhamento> acompanhamentos(Identidade quem, Long colaboradorId);
}
