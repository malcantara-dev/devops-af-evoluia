package br.edu.evoluia.competencia.adapter.out.messaging;

import br.edu.evoluia.competencia.application.port.out.PublicadorDeTreinamentoPort;
import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Producer: o proprio Spring Boot publica no RabbitMQ (e nao o FastAPI). Assim o pedido de treino
 * nao depende do servico de ML estar de pe. So consideramos publicado depois do publisher confirm.
 */
@Component
public class RabbitTreinamentoPublisher implements PublicadorDeTreinamentoPort {

    private static final Logger log = LoggerFactory.getLogger(RabbitTreinamentoPublisher.class);
    private static final long ESPERA_CONFIRMACAO_MS = 5000;

    private final RabbitTemplate rabbit;

    public RabbitTreinamentoPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @Override
    public boolean publicar(SolicitacaoTreinamento s) {
        Map<String, Object> mensagem = Map.of(
                "jobId", s.getId().toString(),
                "semente", s.getSemente(),
                "solicitante", s.getSolicitante(),
                "motivo", s.getMotivo(),
                "solicitadoEm", s.getCriadaEm().toString());
        try {
            return Boolean.TRUE.equals(rabbit.invoke(operacoes -> {
                operacoes.convertAndSend("", FilasTreinamentoConfig.FILA_SOLICITACOES, mensagem, m -> {
                    m.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    m.getMessageProperties().setMessageId(s.getId().toString());
                    return m;
                });
                operacoes.waitForConfirmsOrDie(ESPERA_CONFIRMACAO_MS);
                return true;
            }));
        } catch (AmqpException e) {
            log.warn("RabbitMQ indisponivel; solicitacao {} fica no outbox para nova tentativa: {}",
                    s.getId(), e.getMessage());
            return false;
        }
    }
}
