package br.edu.evoluia.orientacao.domain.agente;

/** Permissoes que o colaborador concede (ou nao) ao agente antes de cada sessao. */
public enum Escopo {
    LER_COMPETENCIA("Ler o seu nível de competência (classificação do ML)"),
    LER_MATRICULAS("Ler as suas matrículas atuais"),
    LER_DOCUMENTOS("Consultar os documentos institucionais e recomendar cursos"),
    ESCREVER_MATRICULA("Propor matrícula em curso (só executa com a sua aprovação)"),
    ESCREVER_ACOMPANHAMENTO("Propor check-in de acompanhamento (só executa com a sua aprovação)");

    private final String descricao;

    Escopo(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }
}
