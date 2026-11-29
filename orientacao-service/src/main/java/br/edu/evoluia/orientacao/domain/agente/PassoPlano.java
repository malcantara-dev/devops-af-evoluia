package br.edu.evoluia.orientacao.domain.agente;

import java.util.Map;

/** Um passo do plano do agente: qual ferramenta, com quais argumentos, por que e o que aconteceu. */
public class PassoPlano {

    private final int numero;
    private final Ferramenta ferramenta;
    private final Map<String, String> argumentos;
    private final String justificativa;
    private StatusPasso status;
    private String resultado;

    public PassoPlano(int numero, Ferramenta ferramenta, Map<String, String> argumentos, String justificativa,
                      StatusPasso status, String resultado) {
        this.numero = numero;
        this.ferramenta = ferramenta;
        this.argumentos = Map.copyOf(argumentos);
        this.justificativa = justificativa;
        this.status = status;
        this.resultado = resultado;
    }

    public boolean aguardandoAprovacao() {
        return status == StatusPasso.AGUARDANDO_APROVACAO;
    }

    void concluir(StatusPasso novoStatus, String novoResultado) {
        this.status = novoStatus;
        this.resultado = novoResultado;
    }

    public int getNumero() { return numero; }
    public Ferramenta getFerramenta() { return ferramenta; }
    public Ferramenta.Agente getAgente() { return ferramenta.agente(); }
    public Map<String, String> getArgumentos() { return argumentos; }
    public String getJustificativa() { return justificativa; }
    public StatusPasso getStatus() { return status; }
    public String getResultado() { return resultado; }
}
