package br.edu.evoluia.orientacao.application.service;

import br.edu.evoluia.orientacao.domain.agente.Ferramenta;
import br.edu.evoluia.orientacao.domain.agente.SessaoAgente;

/**
 * Ponto unico que decide se o agente pode usar uma ferramenta. O LLM nunca executa nada direto:
 * ele so propoe, e esta politica decide (permitir, pedir aprovacao humana ou negar).
 */
public class PoliticaDeConsentimento {

    public enum Decisao { PERMITIDA, PRECISA_APROVACAO, NEGADA }

    public record Resultado(Decisao decisao, String motivo) {
    }

    public Resultado avaliar(SessaoAgente sessao, Ferramenta ferramenta) {
        if (!sessao.autorizou(ferramenta.escopo())) {
            return new Resultado(Decisao.NEGADA, "Sem consentimento do colaborador para: "
                    + ferramenta.escopo().descricao());
        }
        if (ferramenta.alteraDados()) {
            return new Resultado(Decisao.PRECISA_APROVACAO, "Ação altera dados: aguarda a aprovação do colaborador");
        }
        return new Resultado(Decisao.PERMITIDA, "Leitura autorizada pelo colaborador");
    }
}
