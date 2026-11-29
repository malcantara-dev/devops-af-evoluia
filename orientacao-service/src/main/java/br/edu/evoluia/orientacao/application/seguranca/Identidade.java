package br.edu.evoluia.orientacao.application.seguranca;

/**
 * RNF03: quem esta pedindo, segundo o gateway (JWT ja validado). E passada aos casos de uso para
 * que a autorizacao e a auditoria aconteçam no nucleo, e nao so na borda HTTP.
 */
public record Identidade(String login, Papel papel, Long colaboradorId) {

    public enum Papel { COLABORADOR, GESTOR, SERVICO }

    public boolean donoDe(Long outroColaboradorId) {
        return papel == Papel.COLABORADOR && colaboradorId != null && colaboradorId.equals(outroColaboradorId);
    }

    public boolean gestor() {
        return papel == Papel.GESTOR;
    }

    /** Leitura: o proprio colaborador ou o gestor. */
    public void exigirAcessoAo(Long outroColaboradorId) {
        if (!gestor() && !donoDe(outroColaboradorId)) {
            throw new AcessoNegadoException("Voce so pode acessar os seus proprios dados");
        }
    }
}
