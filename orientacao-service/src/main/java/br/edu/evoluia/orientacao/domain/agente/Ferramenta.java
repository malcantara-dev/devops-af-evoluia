package br.edu.evoluia.orientacao.domain.agente;

/**
 * Ferramentas que os agentes podem usar. Cada uma pertence a um agente especializado, exige um
 * escopo concedido pelo colaborador e, se alterar dados, so roda depois de aprovacao humana.
 */
public enum Ferramenta {
    CONSULTAR_NIVEL_COMPETENCIA(Agente.DIAGNOSTICO, Escopo.LER_COMPETENCIA, false,
            "Consulta o ultimo nivel de competencia classificado pelo ML"),
    CONSULTAR_MATRICULAS(Agente.DIAGNOSTICO, Escopo.LER_MATRICULAS, false,
            "Lista as matriculas atuais do colaborador no Core"),
    RECOMENDAR_CURSOS_RAG(Agente.RECOMENDACAO, Escopo.LER_DOCUMENTOS, false,
            "Recomenda cursos com RAG sobre os documentos institucionais"),
    MATRICULAR_EM_CURSO(Agente.ACOMPANHAMENTO, Escopo.ESCREVER_MATRICULA, true,
            "Matricula o colaborador em um curso do catalogo"),
    AGENDAR_ACOMPANHAMENTO(Agente.ACOMPANHAMENTO, Escopo.ESCREVER_ACOMPANHAMENTO, true,
            "Agenda um check-in de acompanhamento com uma meta");

    public enum Agente {
        /** Entende o ponto de partida do colaborador. */
        DIAGNOSTICO,
        /** Busca nos documentos o que estudar. */
        RECOMENDACAO,
        /** Transforma a recomendacao em acoes e acompanha o progresso. */
        ACOMPANHAMENTO
    }

    private final Agente agente;
    private final Escopo escopo;
    private final boolean alteraDados;
    private final String descricao;

    Ferramenta(Agente agente, Escopo escopo, boolean alteraDados, String descricao) {
        this.agente = agente;
        this.escopo = escopo;
        this.alteraDados = alteraDados;
        this.descricao = descricao;
    }

    public Agente agente() { return agente; }
    public Escopo escopo() { return escopo; }
    public boolean alteraDados() { return alteraDados; }
    public String descricao() { return descricao; }
}
