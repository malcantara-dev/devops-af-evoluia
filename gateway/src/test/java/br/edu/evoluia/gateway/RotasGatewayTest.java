package br.edu.evoluia.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class RotasGatewayTest {

    @Autowired
    private RouteLocator rotas;

    @Test
    void registraAsRotasDosServicos() {
        List<String> ids = rotas.getRoutes().map(Route::getId).collectList().block();
        assertThat(ids).contains("core", "competencia", "orientacao");
    }
}
