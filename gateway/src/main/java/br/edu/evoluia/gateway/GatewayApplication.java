package br.edu.evoluia.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Ponto unico de entrada (north-south) da EvoluIA. O front-end so conhece o gateway;
// e ele que decide para qual servico cada rota /api/** vai.
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
