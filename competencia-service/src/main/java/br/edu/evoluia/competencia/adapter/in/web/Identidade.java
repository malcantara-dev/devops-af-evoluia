package br.edu.evoluia.competencia.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * RNF03: quem esta chamando, segundo o gateway (cabecalhos X-Usuario-* ja validados pelo JWT).
 * Colaborador so enxerga os proprios dados; gestor enxerga todos; SERVICO e chamada interna.
 */
public record Identidade(String login, String papel, Long colaboradorId) {

    public boolean gestor() {
        return "GESTOR".equals(papel);
    }

    public boolean servicoInterno() {
        return "SERVICO".equals(papel);
    }

    public void exigirAcessoAo(Long outroColaboradorId) {
        if (gestor() || servicoInterno()) {
            return;
        }
        if (colaboradorId == null || !colaboradorId.equals(outroColaboradorId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Voce so pode acessar os seus proprios dados");
        }
    }

    public void exigirGestor() {
        if (!gestor()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acao exclusiva do gestor de desenvolvimento");
        }
    }
}
