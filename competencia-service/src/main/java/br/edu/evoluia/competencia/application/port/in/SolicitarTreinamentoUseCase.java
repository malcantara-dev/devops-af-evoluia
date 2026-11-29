package br.edu.evoluia.competencia.application.port.in;

import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de entrada do RNF02: aceitar pedidos de treinamento sem depender do ML estar no ar. */
public interface SolicitarTreinamentoUseCase {

    SolicitacaoTreinamento solicitar(String solicitante, String motivo);

    /** Reenvia ao broker o que ficou RECEBIDA (broker fora do ar na hora do pedido). */
    int republicarPendentes();

    List<SolicitacaoTreinamento> listar();

    Optional<SolicitacaoTreinamento> buscar(UUID id);
}
