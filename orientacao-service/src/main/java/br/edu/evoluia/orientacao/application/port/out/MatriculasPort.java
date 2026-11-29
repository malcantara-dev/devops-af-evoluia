package br.edu.evoluia.orientacao.application.port.out;

import java.util.List;

/** Matriculas do colaborador (dono dos dados: Core). */
public interface MatriculasPort {

    record MatriculaAtual(Long id, String cursoTitulo, String status) {
    }

    List<MatriculaAtual> listar(Long colaboradorId);

    MatriculaAtual matricular(Long colaboradorId, Long cursoId);
}
