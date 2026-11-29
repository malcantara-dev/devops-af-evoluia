package br.edu.evoluia.orientacao.adapter.out.http;

import br.edu.evoluia.orientacao.application.port.out.NivelCompetenciaPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;
import java.util.Optional;

/**
 * Consulta o ultimo nivel classificado pelo ML (RF02) no competencia-service. Se o servico estiver
 * fora do ar, a recomendacao segue sem o nivel (degradacao controlada), em vez de falhar.
 */
@Component
public class CompetenciaNivelAdapter implements NivelCompetenciaPort {

    private static final Logger log = LoggerFactory.getLogger(CompetenciaNivelAdapter.class);

    private final RestClient http;

    public CompetenciaNivelAdapter(@Value("${servicos.competencia.url}") String url,
                                   @Value("${servicos.timeout-ms:3000}") int timeoutMs) {
        this.http = ClientesHttp.criar(url, timeoutMs);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Optional<String> nivelAtual(Long colaboradorId) {
        try {
            // Chamada interna (leste-oeste): se identifica como servico; o usuario ja foi autorizado aqui.
            Map<String, Object> resultado = http.get().uri("/api/competencias/colaboradores/{id}/nivel", colaboradorId)
                    .header("X-Usuario-Login", "orientacao-service").header("X-Usuario-Papel", "SERVICO")
                    .retrieve().body(Map.class);
            if (resultado == null || !(resultado.get("classificacao") instanceof Map<?, ?> classificacao)) {
                return Optional.empty();
            }
            return Optional.ofNullable((String) ((Map<String, Object>) classificacao).get("nivel"));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            log.warn("competencia-service indisponivel, seguindo sem o nivel: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
