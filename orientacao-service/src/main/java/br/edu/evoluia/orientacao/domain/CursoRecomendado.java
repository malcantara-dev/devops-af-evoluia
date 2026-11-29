package br.edu.evoluia.orientacao.domain;

import java.util.List;

public record CursoRecomendado(Long cursoId, String titulo, String justificativa, List<String> fontes) {
}
