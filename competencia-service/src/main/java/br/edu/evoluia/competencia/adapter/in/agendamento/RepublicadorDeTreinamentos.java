package br.edu.evoluia.competencia.adapter.in.agendamento;

import br.edu.evoluia.competencia.application.port.in.SolicitarTreinamentoUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Relay do outbox: de tempos em tempos reenvia ao RabbitMQ o que ficou RECEBIDA. */
@Component
@ConditionalOnProperty(name = "treinamento.republicador.ativo", havingValue = "true", matchIfMissing = true)
public class RepublicadorDeTreinamentos {

    private static final Logger log = LoggerFactory.getLogger(RepublicadorDeTreinamentos.class);

    private final SolicitarTreinamentoUseCase casoDeUso;

    public RepublicadorDeTreinamentos(SolicitarTreinamentoUseCase casoDeUso) {
        this.casoDeUso = casoDeUso;
    }

    @Scheduled(fixedDelayString = "${treinamento.republicador.intervalo-ms:5000}")
    public void republicar() {
        int publicadas = casoDeUso.republicarPendentes();
        if (publicadas > 0) {
            log.info("Outbox: {} solicitacao(oes) de treinamento entregue(s) ao RabbitMQ", publicadas);
        }
    }
}
