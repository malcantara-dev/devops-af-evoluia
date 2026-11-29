package br.edu.evoluia.orientacao.adapter.out.http;

import br.edu.evoluia.orientacao.application.ServicoIndisponivelException;
import br.edu.evoluia.orientacao.application.port.out.BuscaDocumentosPort;
import br.edu.evoluia.orientacao.domain.TrechoDocumento;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/** Adapter REST para a recuperacao de documentos do ia-service (FastAPI, BM25). */
@Component
public class IaServiceDocumentosAdapter implements BuscaDocumentosPort {

    private final RestClient http;

    public IaServiceDocumentosAdapter(@Value("${servicos.ia-service.url}") String url,
                                      @Value("${servicos.timeout-ms:3000}") int timeoutMs) {
        this.http = ClientesHttp.criar(url, timeoutMs);
    }

    record Resposta(List<TrechoDocumento> trechos) {
    }

    @Override
    public List<TrechoDocumento> buscar(String consulta, int quantidade) {
        try {
            Resposta resposta = http.post().uri("/documentos/buscar")
                    .body(Map.of("consulta", consulta, "k", quantidade))
                    .retrieve().body(Resposta.class);
            return resposta == null || resposta.trechos() == null ? List.of() : resposta.trechos();
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException("Base de documentos institucionais indisponivel", e);
        }
    }
}
