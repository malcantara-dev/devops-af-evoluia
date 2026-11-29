package br.edu.evoluia.competencia.domain;

public enum StatusTreinamento {
    /** Aceita e gravada no banco, ainda nao entregue ao broker (outbox). */
    RECEBIDA,
    /** Entregue ao RabbitMQ: espera o worker de ML, mesmo que ele esteja fora do ar. */
    NA_FILA,
    /** O worker pegou a mensagem e esta treinando (com percentual de progresso). */
    EM_TREINAMENTO,
    /** Nova versao do modelo publicada, com as metricas de avaliacao. */
    CONCLUIDA,
    /** O treino falhou; a mensagem foi para a DLQ para analise. */
    FALHOU;

    public boolean terminal() {
        return this == CONCLUIDA || this == FALHOU;
    }
}
