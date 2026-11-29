package br.edu.evoluia.orientacao.application.port.out;

import br.edu.evoluia.orientacao.domain.CursoCatalogo;

import java.util.List;

/** Catalogo oficial de cursos (dono dos dados: Core). */
public interface CatalogoCursosPort {

    List<CursoCatalogo> listar();
}
