package br.edu.evoluia.orientacao.domain;

import java.util.List;

/** Resultado do RF03: cursos do catalogo, justificados e com as fontes que os sustentam. */
public record Recomendacao(
        Long colaboradorId,
        String nivel,
        String objetivo,
        String resumo,
        List<CursoRecomendado> cursos,
        List<TrechoDocumento> fontes,
        ModoGeracao modo,
        String observacao) {
}
