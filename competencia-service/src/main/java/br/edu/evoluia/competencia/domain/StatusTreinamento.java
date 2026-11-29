package br.edu.evoluia.competencia.domain;

public enum StatusTreinamento {
    /** Aceita e gravada no banco, ainda nao entregue ao broker (outbox). */
    RECEBIDA,
    /** Entregue ao RabbitMQ: espera o worker de ML, mesmo que ele esteja fora do ar. */
    NA_FILA
}
