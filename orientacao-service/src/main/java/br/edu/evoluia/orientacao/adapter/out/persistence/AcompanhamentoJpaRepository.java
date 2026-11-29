package br.edu.evoluia.orientacao.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface AcompanhamentoJpaRepository extends JpaRepository<AcompanhamentoEntity, UUID> {

    List<AcompanhamentoEntity> findByColaboradorIdOrderByDataAsc(Long colaboradorId);
}
