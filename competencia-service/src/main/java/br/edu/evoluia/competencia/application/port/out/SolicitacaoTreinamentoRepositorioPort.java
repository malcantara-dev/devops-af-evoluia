package br.edu.evoluia.competencia.application.port.out;

import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SolicitacaoTreinamentoRepositorioPort {

    SolicitacaoTreinamento salvar(SolicitacaoTreinamento solicitacao);

    Optional<SolicitacaoTreinamento> buscar(UUID id);

    List<SolicitacaoTreinamento> listarRecentes();

    List<SolicitacaoTreinamento> aguardandoPublicacao();
}
