package br.edu.evoluia.orientacao.domain.agente;

public enum StatusPasso {
    /** Ferramenta de leitura executada automaticamente (havia consentimento). */
    EXECUTADO,
    /** O colaborador nao concedeu o escopo: o agente nao pode usar a ferramenta. */
    BLOQUEADO,
    /** Acao que altera dados: espera o colaborador aprovar ou rejeitar. */
    AGUARDANDO_APROVACAO,
    APROVADO_E_EXECUTADO,
    REJEITADO,
    FALHOU
}
