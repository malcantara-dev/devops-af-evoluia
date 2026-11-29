package br.edu.evoluia.competencia.adapter.in.web;

import br.edu.evoluia.competencia.application.port.in.ClassificarCompetenciaUseCase;
import br.edu.evoluia.competencia.application.port.out.ClassificadorDeCompetenciaPort;
import br.edu.evoluia.competencia.domain.ResultadoAvaliacao;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Adapter de entrada (REST). Chega aqui pelo gateway: /api/competencias/** */
@RestController
@RequestMapping("/api/competencias")
public class CompetenciaController {

    private final ClassificarCompetenciaUseCase casoDeUso;
    private final ClassificadorDeCompetenciaPort classificador;
    private final Timer tempoDeClassificacao;

    public CompetenciaController(ClassificarCompetenciaUseCase casoDeUso, ClassificadorDeCompetenciaPort classificador,
                                 MeterRegistry metricas) {
        this.casoDeUso = casoDeUso;
        this.classificador = classificador;
        // Percentis publicados no /actuator/prometheus: e assim que medimos o p95 do RNF01.
        this.tempoDeClassificacao = Timer.builder("competencia.classificacao")
                .description("Tempo para classificar o nivel de competencia")
                .publishPercentiles(0.5, 0.95, 0.99)
                .publishPercentileHistogram()
                .register(metricas);
    }

    @PostMapping("/avaliacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public ResultadoAvaliacao avaliar(Identidade identidade, @Valid @RequestBody AvaliacaoRequest pedido) {
        identidade.exigirAcessoAo(pedido.colaboradorId());
        return tempoDeClassificacao.record(() -> casoDeUso.classificar(pedido.colaboradorId(), pedido.paraDominio()));
    }

    @GetMapping("/colaboradores/{colaboradorId}/avaliacoes")
    public List<ResultadoAvaliacao> historico(Identidade identidade, @PathVariable Long colaboradorId) {
        identidade.exigirAcessoAo(colaboradorId);
        return casoDeUso.historico(colaboradorId);
    }

    @GetMapping("/colaboradores/{colaboradorId}/nivel")
    public ResponseEntity<ResultadoAvaliacao> nivelAtual(Identidade identidade, @PathVariable Long colaboradorId) {
        identidade.exigirAcessoAo(colaboradorId);
        return ResponseEntity.of(casoDeUso.nivelAtual(colaboradorId));
    }

    @GetMapping("/modelo")
    public Map<String, Object> modelo(Identidade identidade) {
        return classificador.modeloAtual();
    }
}
