package br.edu.evoluia.competencia.domain;

import java.util.Map;

/** Resposta do modelo de ML: o nivel previsto, a confianca e qual versao do modelo respondeu. */
public record Classificacao(
        NivelCompetencia nivel,
        double confianca,
        Map<String, Double> probabilidades,
        String versaoModelo) {

    public boolean confiancaBaixa() {
        return confianca < 0.6;
    }
}
