package br.edu.evoluia.orientacao.domain;

/** Trecho de documento institucional recuperado pelo ia-service (o "R" do RAG). */
public record TrechoDocumento(String documentoId, String titulo, String secao, String texto, double score) {

    public String referencia() {
        return documentoId + "#" + secao;
    }
}
