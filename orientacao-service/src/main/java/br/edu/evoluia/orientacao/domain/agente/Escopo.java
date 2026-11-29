package br.edu.evoluia.orientacao.domain.agente;

/** Permissoes que o colaborador concede (ou nao) ao agente antes de cada sessao. */
public enum Escopo {
    LER_COMPETENCIA("Ler o seu nivel de competencia (classificacao do ML)"),
    LER_MATRICULAS("Ler as suas matriculas atuais"),
    LER_DOCUMENTOS("Consultar os documentos institucionais e recomendar cursos"),
    ESCREVER_MATRICULA("Propor matricula em curso (executa so com a sua aprovacao)"),
    ESCREVER_ACOMPANHAMENTO("Propor check-in de acompanhamento (executa so com a sua aprovacao)");

    private final String descricao;

    Escopo(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }
}
