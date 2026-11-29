package br.edu.evoluia.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/** RNF03 no gateway: login, 401 sem token, 403 por papel e identidade propagada sem falsificacao. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SegurancaGatewayTest {

    static final Map<String, String> CABECALHOS_RECEBIDOS = new ConcurrentHashMap<>();
    static HttpServer servicoFalso;

    @DynamicPropertySource
    static void rotasParaServicoFalso(DynamicPropertyRegistry registro) throws IOException {
        servicoFalso = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servicoFalso.createContext("/", troca -> {
            CABECALHOS_RECEBIDOS.clear();
            troca.getRequestHeaders().forEach((nome, valores) -> CABECALHOS_RECEBIDOS.put(nome.toLowerCase(), valores.get(0)));
            byte[] corpo = "[]".getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json");
            troca.sendResponseHeaders(200, corpo.length);
            troca.getResponseBody().write(corpo);
            troca.close();
        });
        servicoFalso.start();
        String url = "http://localhost:" + servicoFalso.getAddress().getPort();
        registro.add("CORE_URL", () -> url);
        registro.add("COMPETENCIA_URL", () -> url);
        registro.add("ORIENTACAO_URL", () -> url);
    }

    @AfterAll
    static void parar() {
        servicoFalso.stop(0);
    }

    @Autowired
    WebTestClient http;

    String token(String login, String senha) {
        Map<?, ?> resposta = http.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("login", login, "senha", senha))
                .exchange().expectStatus().isOk().expectBody(Map.class).returnResult().getResponseBody();
        return (String) resposta.get("token");
    }

    @Test
    void loginComSenhaErradaNaoEmiteToken() {
        http.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("login", "ana", "senha", "errada"))
                .exchange().expectStatus().isUnauthorized()
                .expectBody().jsonPath("$.mensagem").isEqualTo("Usuario ou senha invalidos");
    }

    @Test
    void semTokenNaoPassaDoGateway() {
        http.get().uri("/api/cursos").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void propagaAIdentidadeDoTokenEIgnoraCabecalhoForjado() {
        http.get().uri("/api/cursos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ana", "ana123"))
                .header("X-Usuario-Papel", "GESTOR")
                .exchange().expectStatus().isOk();

        assertThat(CABECALHOS_RECEBIDOS).containsEntry("x-usuario-login", "ana")
                .containsEntry("x-usuario-papel", "COLABORADOR")
                .containsEntry("x-colaborador-id", "1");
    }

    @Test
    void soOGestorSolicitaTreinamentoDoModelo() {
        http.post().uri("/api/treinamentos").contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ana", "ana123"))
                .exchange().expectStatus().isForbidden();

        http.post().uri("/api/treinamentos").contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("gestor", "gestor123"))
                .exchange().expectStatus().isOk();
        assertThat(CABECALHOS_RECEBIDOS).containsEntry("x-usuario-papel", "GESTOR");
    }

    @Test
    void tokenAdulteradoEhRecusado() {
        String token = token("ana", "ana123");
        String adulterado = token.substring(0, token.length() - 3) + "abc";
        http.get().uri("/api/cursos").header(HttpHeaders.AUTHORIZATION, "Bearer " + adulterado)
                .exchange().expectStatus().isUnauthorized();
    }
}
