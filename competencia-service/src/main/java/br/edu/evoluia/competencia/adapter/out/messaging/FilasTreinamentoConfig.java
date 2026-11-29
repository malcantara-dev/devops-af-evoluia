package br.edu.evoluia.competencia.adapter.out.messaging;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologia do treinamento no RabbitMQ. Usamos o exchange padrao (direct): a routing key e o nome
 * da fila. As filas sao duraveis e as mensagens persistentes, entao sobrevivem a reinicio do broker.
 * O worker Python declara as mesmas filas com os mesmos argumentos (a ordem de subida nao importa).
 */
@Configuration
public class FilasTreinamentoConfig {

    public static final String FILA_SOLICITACOES = "ml.treinamento.solicitacoes";
    public static final String FILA_SOLICITACOES_DLQ = "ml.treinamento.solicitacoes.dlq";
    public static final String FILA_EVENTOS = "ml.treinamento.eventos";

    @Bean
    Queue filaSolicitacoesDeTreinamento() {
        // Mensagem que o worker rejeitar (nack sem requeue) vai para a DLQ em vez de travar a fila.
        return QueueBuilder.durable(FILA_SOLICITACOES)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", FILA_SOLICITACOES_DLQ)
                .build();
    }

    @Bean
    Queue filaSolicitacoesDeTreinamentoDlq() {
        return QueueBuilder.durable(FILA_SOLICITACOES_DLQ).build();
    }

    /** RF05: o worker publica aqui o andamento de cada treino (EM_TREINAMENTO, CONCLUIDA, FALHOU). */
    @Bean
    Queue filaEventosDeTreinamento() {
        return QueueBuilder.durable(FILA_EVENTOS).build();
    }

    @Bean
    MessageConverter conversorJson() {
        return new Jackson2JsonMessageConverter();
    }
}
