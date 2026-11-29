package br.edu.evoluia.competencia.application.port.out;

import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SolicitacaoTreinamentoRepositorioPort {

    SolicitacaoTreinamento salvar(SolicitacaoTreinamento solicitacao);

    Optional<SolicitacaoTreinamento> buscar(UUID id);

    List<SolicitacaoTreinamento> listarRecentes();

    List<SolicitacaoTreinamento> aguardandoPublicacao();

    /** Atualizacoes atomicas: a publicacao e os eventos do worker podem acontecer ao mesmo tempo. */
    void registrarTentativa(UUID id, Instant agora);

    boolean marcarNaFila(UUID id, Instant agora);

    void salvarAndamento(SolicitacaoTreinamento solicitacao);
}
