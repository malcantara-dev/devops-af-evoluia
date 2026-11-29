package br.edu.evoluia.orientacao.application.port.in;

import br.edu.evoluia.orientacao.domain.Recomendacao;

/** Porta de entrada do RF03: recomendar cursos com base nos documentos institucionais (RAG). */
public interface RecomendarCursosUseCase {

    Recomendacao recomendar(Long colaboradorId, String objetivo);
}
