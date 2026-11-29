package br.edu.evoluia.orientacao.adapter.out.http;

import br.edu.evoluia.orientacao.application.ServicoIndisponivelException;
import br.edu.evoluia.orientacao.application.port.out.CatalogoCursosPort;
import br.edu.evoluia.orientacao.domain.CursoCatalogo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

/** Le o catalogo oficial direto do Core, pela rede interna (comunicacao leste-oeste, sem gateway). */
@Component
public class CoreCatalogoAdapter implements CatalogoCursosPort {

    private final RestClient http;

    public CoreCatalogoAdapter(@Value("${servicos.core.url}") String url,
                               @Value("${servicos.timeout-ms:3000}") int timeoutMs) {
        this.http = ClientesHttp.criar(url, timeoutMs);
    }

    @Override
    public List<CursoCatalogo> listar() {
        try {
            List<CursoCatalogo> cursos = http.get().uri("/api/cursos").retrieve()
                    .body(new ParameterizedTypeReference<List<CursoCatalogo>>() { });
            return cursos == null ? List.of() : cursos;
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException("Catalogo de cursos (Core) indisponivel", e);
        }
    }
}
