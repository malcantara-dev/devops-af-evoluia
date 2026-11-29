package br.edu.evoluia.orientacao.domain;

public enum ModoGeracao {
    /** Texto gerado pelo LLM (Spring AI) a partir dos trechos recuperados. */
    LLM,
    /** LLM indisponivel ou resposta invalida: recomendacao extrativa, direto dos documentos. */
    FALLBACK
}
