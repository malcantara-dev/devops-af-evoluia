package br.edu.evoluia.competencia.adapter.out.persistence;

import br.edu.evoluia.competencia.domain.StatusTreinamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface SolicitacaoTreinamentoJpaRepository extends JpaRepository<SolicitacaoTreinamentoEntity, UUID> {

    List<SolicitacaoTreinamentoEntity> findTop50ByOrderByCriadaEmDesc();

    List<SolicitacaoTreinamentoEntity> findByStatusOrderByCriadaEmAsc(StatusTreinamento status);
}
