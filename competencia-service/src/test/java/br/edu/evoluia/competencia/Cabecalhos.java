package br.edu.evoluia.competencia;

import org.springframework.http.HttpHeaders;

/** Cabecalhos que o gateway coloca depois de validar o JWT (RNF03). */
final class Cabecalhos {

    private Cabecalhos() {
    }

    static HttpHeaders colaborador(long id) {
        HttpHeaders h = new HttpHeaders();
        h.add("X-Usuario-Login", "colaborador" + id);
        h.add("X-Usuario-Papel", "COLABORADOR");
        h.add("X-Colaborador-Id", String.valueOf(id));
        return h;
    }

    static HttpHeaders gestor() {
        HttpHeaders h = new HttpHeaders();
        h.add("X-Usuario-Login", "gestor");
        h.add("X-Usuario-Papel", "GESTOR");
        return h;
    }
}
