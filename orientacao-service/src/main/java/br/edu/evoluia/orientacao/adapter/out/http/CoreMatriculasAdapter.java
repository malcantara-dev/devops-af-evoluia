package br.edu.evoluia.orientacao.adapter.out.http;

import br.edu.evoluia.orientacao.application.ServicoIndisponivelException;
import br.edu.evoluia.orientacao.application.port.out.MatriculasPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/** Le e cria matriculas no Core (REST sincrono na rede interna). */
@Component
public class CoreMatriculasAdapter implements MatriculasPort {

    private final RestClient http;

    public CoreMatriculasAdapter(@Value("${servicos.core.url}") String url,
                                 @Value("${servicos.timeout-ms:3000}") int timeoutMs) {
        this.http = ClientesHttp.criar(url, timeoutMs);
    }

    @Override
    public List<MatriculaAtual> listar(Long colaboradorId) {
        try {
            List<MatriculaAtual> lista = http.get().uri("/api/matriculas/usuario/{id}", colaboradorId).retrieve()
                    .body(new ParameterizedTypeReference<List<MatriculaAtual>>() { });
            return lista == null ? List.of() : lista;
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException("Matriculas (Core) indisponiveis", e);
        }
    }

    @Override
    public MatriculaAtual matricular(Long colaboradorId, Long cursoId) {
        try {
            return http.post().uri("/api/matriculas")
                    .body(Map.of("usuarioId", colaboradorId, "cursoId", cursoId))
                    .retrieve().body(MatriculaAtual.class);
        } catch (HttpClientErrorException e) {
            throw new IllegalStateException("O Core recusou a matricula: " + e.getResponseBodyAsString(), e);
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException("Matriculas (Core) indisponiveis", e);
        }
    }
}
