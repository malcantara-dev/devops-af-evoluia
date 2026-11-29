package br.edu.evoluia.orientacao.adapter.out.http;

import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Chamadas sincronas entre servicos sempre com timeout: um servico lento nao trava o outro. */
final class ClientesHttp {

    private ClientesHttp() {
    }

    static RestClient criar(String baseUrl, int timeoutMs) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Math.min(timeoutMs, 1000));
        fabrica.setReadTimeout(timeoutMs);
        // Buffering: envia o corpo com Content-Length (sem chunked), aceito por qualquer servidor HTTP.
        return RestClient.builder().baseUrl(baseUrl).requestFactory(new BufferingClientHttpRequestFactory(fabrica)).build();
    }
}
