package br.edu.evoluia.competencia.application.port.out;

import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;

/** Porta de saida para o broker. Devolve true so quando o broker confirmou a mensagem. */
public interface PublicadorDeTreinamentoPort {

    boolean publicar(SolicitacaoTreinamento solicitacao);
}
