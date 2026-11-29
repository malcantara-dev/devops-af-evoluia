package br.edu.evoluia.competencia.application.port.in;

import br.edu.evoluia.competencia.domain.EventoTreinamento;

/** Porta de entrada do RF05: registrar o andamento que o worker de ML informa por evento. */
public interface AcompanharTreinamentoUseCase {

    boolean registrarEvento(EventoTreinamento evento);
}
