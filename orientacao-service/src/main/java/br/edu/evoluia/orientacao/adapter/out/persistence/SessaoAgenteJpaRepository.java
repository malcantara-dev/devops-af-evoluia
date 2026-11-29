package br.edu.evoluia.orientacao.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface SessaoAgenteJpaRepository extends JpaRepository<SessaoAgenteEntity, UUID> {

    List<SessaoAgenteEntity> findTop20ByColaboradorIdOrderByCriadaEmDesc(Long colaboradorId);
}
