package br.edu.evoluia.competencia.adapter.out.persistence;

import br.edu.evoluia.competencia.domain.StatusTreinamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

interface SolicitacaoTreinamentoJpaRepository extends JpaRepository<SolicitacaoTreinamentoEntity, UUID> {

    List<SolicitacaoTreinamentoEntity> findTop50ByOrderByCriadaEmDesc();

    List<SolicitacaoTreinamentoEntity> findByStatusOrderByCriadaEmAsc(StatusTreinamento status);

    @Modifying(clearAutomatically = true)
    @Query("update SolicitacaoTreinamentoEntity s set s.tentativasDePublicacao = s.tentativasDePublicacao + 1, "
            + "s.atualizadaEm = :agora where s.id = :id")
    int registrarTentativa(@Param("id") UUID id, @Param("agora") Instant agora);

    @Modifying(clearAutomatically = true)
    @Query("update SolicitacaoTreinamentoEntity s set s.status = :naFila, s.atualizadaEm = :agora "
            + "where s.id = :id and s.status = :recebida")
    int marcarNaFila(@Param("id") UUID id, @Param("agora") Instant agora,
                     @Param("recebida") StatusTreinamento recebida, @Param("naFila") StatusTreinamento naFila);
}
