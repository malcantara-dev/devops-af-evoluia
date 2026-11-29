package br.edu.evoluia.orientacao.application.port.out;

import br.edu.evoluia.orientacao.domain.TrechoDocumento;

import java.util.List;

/** Recuperacao dos trechos institucionais (implementada pelo ia-service, FastAPI). */
public interface BuscaDocumentosPort {

    List<TrechoDocumento> buscar(String consulta, int quantidade);
}
