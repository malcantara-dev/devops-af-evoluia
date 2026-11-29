package br.edu.evoluia.competencia.adapter.in.messaging;

import br.edu.evoluia.competencia.adapter.out.messaging.FilasTreinamentoConfig;
import br.edu.evoluia.competencia.application.port.in.AcompanharTreinamentoUseCase;
import br.edu.evoluia.competencia.domain.EventoTreinamento;
import br.edu.evoluia.competencia.domain.StatusTreinamento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Consumer do RF05: le os eventos de andamento que o ml-worker publica no RabbitMQ e atualiza a
 * solicitacao. E assincrono de proposito: o competencia-service nao precisa perguntar ao ML
 * "ja terminou?"; o proprio worker avisa quando algo muda.
 */
@Component
public class EventosTreinamentoListener {

    private static final Logger log = LoggerFactory.getLogger(EventosTreinamentoListener.class);

    private final AcompanharTreinamentoUseCase casoDeUso;

    public EventosTreinamentoListener(AcompanharTreinamentoUseCase casoDeUso) {
        this.casoDeUso = casoDeUso;
    }

    public record EventoMensagem(String jobId, String status, Integer progresso, String etapa, String versaoModelo,
                                 Double acuracia, Double f1Macro, String mensagem, String ocorridoEm) {

        EventoTreinamento paraDominio() {
            return new EventoTreinamento(UUID.fromString(jobId), StatusTreinamento.valueOf(status),
                    progresso == null ? 0 : progresso, etapa, versaoModelo, acuracia, f1Macro, mensagem,
                    ocorridoEm == null ? Instant.now() : Instant.parse(ocorridoEm));
        }
    }

    @RabbitListener(queues = FilasTreinamentoConfig.FILA_EVENTOS)
    public void aoReceber(EventoMensagem mensagem) {
        try {
            if (!casoDeUso.registrarEvento(mensagem.paraDominio())) {
                log.debug("Evento ignorado (repetido, fora de ordem ou de job desconhecido): {}", mensagem);
            }
        } catch (IllegalArgumentException e) {
            // Evento malformado nao pode travar a fila: registra e descarta.
            log.warn("Evento de treinamento invalido descartado: {} ({})", mensagem, e.getMessage());
        }
    }
}
