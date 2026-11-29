package br.edu.evoluia.competencia.domain;

import java.time.Instant;
import java.util.UUID;

/** Evento publicado pelo ml-worker na fila ml.treinamento.eventos a cada etapa do treino (RF05). */
public record EventoTreinamento(
        UUID jobId,
        StatusTreinamento status,
        int progresso,
        String etapa,
        String versaoModelo,
        Double acuracia,
        Double f1Macro,
        String mensagem,
        Instant ocorridoEm) {
}
