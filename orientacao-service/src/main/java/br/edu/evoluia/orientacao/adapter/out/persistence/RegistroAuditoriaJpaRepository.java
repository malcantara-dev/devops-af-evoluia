package br.edu.evoluia.orientacao.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface RegistroAuditoriaJpaRepository extends JpaRepository<RegistroAuditoriaEntity, UUID> {
}
