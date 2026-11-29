package br.edu.evoluia.gateway.seguranca;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Repassa aos servicos quem e o usuario, ja validado pelo gateway. Antes apaga qualquer cabecalho
 * X-Usuario-* vindo do cliente: ninguem consegue se passar por outra pessoa forjando o cabecalho.
 */
@Component
public class PropagarIdentidadeFilter implements GlobalFilter, Ordered {

    public static final String LOGIN = "X-Usuario-Login";
    public static final String PAPEL = "X-Usuario-Papel";
    public static final String COLABORADOR = "X-Colaborador-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest limpa = exchange.getRequest().mutate().headers(h -> {
            h.remove(LOGIN);
            h.remove(PAPEL);
            h.remove(COLABORADOR);
        }).build();

        return exchange.getPrincipal()
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .map(token -> {
                    Object colaborador = token.getToken().getClaims().get("colaboradorId");
                    return limpa.mutate()
                            .header(LOGIN, token.getToken().getSubject())
                            .header(PAPEL, String.valueOf(token.getToken().getClaims().get("papel")))
                            .header(COLABORADOR, colaborador == null ? "" : String.valueOf(colaborador))
                            .build();
                })
                .defaultIfEmpty(limpa)
                .flatMap(requisicao -> chain.filter(exchange.mutate().request(requisicao).build()));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
