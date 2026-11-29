package br.edu.evoluia.competencia.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface EventoTreinamentoJpaRepository extends JpaRepository<EventoTreinamentoEntity, Long> {

    List<EventoTreinamentoEntity> findBySolicitacaoIdOrderByIdAsc(UUID solicitacaoId);

    long countBySolicitacaoId(UUID solicitacaoId);
}
