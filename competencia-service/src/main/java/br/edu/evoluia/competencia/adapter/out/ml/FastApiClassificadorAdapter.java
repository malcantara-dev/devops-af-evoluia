package br.edu.evoluia.competencia.adapter.out.ml;

import br.edu.evoluia.competencia.application.ClassificadorIndisponivelException;
import br.edu.evoluia.competencia.application.port.out.ClassificadorDeCompetenciaPort;
import br.edu.evoluia.competencia.domain.AvaliacaoCompetencia;
import br.edu.evoluia.competencia.domain.Classificacao;
import br.edu.evoluia.competencia.domain.NivelCompetencia;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/**
 * Adapter REST sincrono para o ml-service (FastAPI). A classificacao precisa de resposta imediata,
 * entao usamos REST com timeout curto: se o ML nao responder em 1,5 s o usuario recebe 503 na hora,
 * em vez de ficar preso (RNF01: 95% das consultas em ate 2 s).
 */
@Component
public class FastApiClassificadorAdapter implements ClassificadorDeCompetenciaPort {

    private final RestClient http;

    public FastApiClassificadorAdapter(@Value("${ml.url}") String mlUrl,
                                       @Value("${ml.timeout-ms:1500}") int timeoutMs) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        // Sob pico (300 usuarios), a fila de conexoes do ML cresce: a conexao tambem usa o orcamento inteiro.
        fabrica.setConnectTimeout(timeoutMs);
        fabrica.setReadTimeout(timeoutMs);
        this.http = RestClient.builder().baseUrl(mlUrl).requestFactory(fabrica).build();
    }

    record RespostaMl(String nivel, double confianca, Map<String, Double> probabilidades, String versaoModelo) {
    }

    @Override
    public Classificacao classificar(AvaliacaoCompetencia avaliacao) {
        try {
            RespostaMl resposta = http.post().uri("/predict").body(avaliacao).retrieve().body(RespostaMl.class);
            if (resposta == null) {
                throw new ClassificadorIndisponivelException("ml-service respondeu vazio", null);
            }
            return new Classificacao(NivelCompetencia.valueOf(resposta.nivel()), resposta.confianca(),
                    resposta.probabilidades(), resposta.versaoModelo());
        } catch (RestClientException e) {
            throw new ClassificadorIndisponivelException("Servico de ML indisponivel no momento", e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> modeloAtual() {
        try {
            return http.get().uri("/modelo").retrieve().body(Map.class);
        } catch (RestClientException e) {
            throw new ClassificadorIndisponivelException("Servico de ML indisponivel no momento", e);
        }
    }
}
