package br.edu.evoluia.competencia.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface AvaliacaoJpaRepository extends JpaRepository<AvaliacaoEntity, Long> {

    List<AvaliacaoEntity> findByColaboradorIdOrderByIdDesc(Long colaboradorId);

    Optional<AvaliacaoEntity> findFirstByColaboradorIdOrderByIdDesc(Long colaboradorId);
}
