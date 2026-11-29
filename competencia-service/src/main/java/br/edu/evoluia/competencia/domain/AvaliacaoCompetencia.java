package br.edu.evoluia.competencia.domain;

/**
 * Respostas da avaliacao de competencias de um colaborador. E o que o modelo de ML recebe.
 * O dominio valida as faixas: uma avaliacao invalida nem chega ao servico de ML.
 */
public record AvaliacaoCompetencia(
        int mesesExperiencia,
        int cursosConcluidos,
        double mediaAvaliacoes,
        int horasEstudoSemana,
        int notaTesteTecnico,
        boolean conheceRest,
        boolean conheceBancoDados) {

    public AvaliacaoCompetencia {
        exigirFaixa("mesesExperiencia", mesesExperiencia, 0, 600);
        exigirFaixa("cursosConcluidos", cursosConcluidos, 0, 200);
        exigirFaixa("mediaAvaliacoes", mediaAvaliacoes, 0, 10);
        exigirFaixa("horasEstudoSemana", horasEstudoSemana, 0, 80);
        exigirFaixa("notaTesteTecnico", notaTesteTecnico, 0, 100);
    }

    private static void exigirFaixa(String campo, double valor, double minimo, double maximo) {
        if (valor < minimo || valor > maximo) {
            throw new IllegalArgumentException(campo + " deve estar entre " + (int) minimo + " e " + (int) maximo);
        }
    }
}
