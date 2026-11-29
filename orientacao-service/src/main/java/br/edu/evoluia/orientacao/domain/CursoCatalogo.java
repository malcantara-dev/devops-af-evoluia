package br.edu.evoluia.orientacao.domain;

import java.text.Normalizer;
import java.util.Locale;

/** Curso do catalogo oficial (fonte: Core). So cursos daqui podem ser recomendados. */
public record CursoCatalogo(Long id, String titulo) {

    public boolean citadoEm(String texto) {
        return normalizar(texto).contains(normalizar(titulo));
    }

    static String normalizar(String texto) {
        String semAcento = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }
}
