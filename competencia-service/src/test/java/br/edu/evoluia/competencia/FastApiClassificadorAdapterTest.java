package br.edu.evoluia.competencia;

import br.edu.evoluia.competencia.adapter.out.ml.FastApiClassificadorAdapter;
import br.edu.evoluia.competencia.application.ClassificadorIndisponivelException;
import br.edu.evoluia.competencia.domain.AvaliacaoCompetencia;
import br.edu.evoluia.competencia.domain.Classificacao;
import br.edu.evoluia.competencia.domain.NivelCompetencia;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Testa o contrato REST com o ml-service usando um servidor HTTP falso na propria JVM. */
class FastApiClassificadorAdapterTest {

    static final AvaliacaoCompetencia AVALIACAO = new AvaliacaoCompetencia(30, 8, 8.2, 6, 74, true, true);
    HttpServer servidor;

    String subirMlFalso(long atrasoMs) throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/predict", troca -> {
            try {
                Thread.sleep(atrasoMs);
            } catch (InterruptedException ignorado) {
                Thread.currentThread().interrupt();
            }
            byte[] corpo = """
                    {"nivel":"AVANCADO","confianca":0.91,
                     "probabilidades":{"AVANCADO":0.91,"INTERMEDIARIO":0.08,"INICIANTE":0.01},
                     "versaoModelo":"v20261201"}""".getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json");
            troca.sendResponseHeaders(200, corpo.length);
            troca.getResponseBody().write(corpo);
            troca.close();
        });
        servidor.start();
        return "http://localhost:" + servidor.getAddress().getPort();
    }

    @AfterEach
    void parar() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    @Test
    void traduzARespostaDoFastApiParaODominio() throws IOException {
        FastApiClassificadorAdapter adapter = new FastApiClassificadorAdapter(subirMlFalso(0), 1500);

        Classificacao c = adapter.classificar(AVALIACAO);

        assertThat(c.nivel()).isEqualTo(NivelCompetencia.AVANCADO);
        assertThat(c.confianca()).isEqualTo(0.91);
        assertThat(c.versaoModelo()).isEqualTo("v20261201");
    }

    @Test
    void estouroDoTimeoutViraClassificadorIndisponivel() throws IOException {
        FastApiClassificadorAdapter adapter = new FastApiClassificadorAdapter(subirMlFalso(800), 200);

        assertThatThrownBy(() -> adapter.classificar(AVALIACAO))
                .isInstanceOf(ClassificadorIndisponivelException.class);
    }

    @Test
    void mlForaDoArViraClassificadorIndisponivel() {
        FastApiClassificadorAdapter adapter = new FastApiClassificadorAdapter("http://localhost:1", 200);

        assertThatThrownBy(() -> adapter.classificar(AVALIACAO))
                .isInstanceOf(ClassificadorIndisponivelException.class);
    }
}
