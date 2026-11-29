package br.edu.evoluia.competencia.adapter.in.web;

import br.edu.evoluia.competencia.application.port.in.SolicitarTreinamentoUseCase;
import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Pedido de treinamento: responde 202 Accepted na hora. O treino em si e assincrono (RabbitMQ +
 * worker Python) e pode levar minutos, entao nao faz sentido o usuario esperar a conexao HTTP.
 */
@RestController
@RequestMapping("/api/treinamentos")
public class TreinamentoController {

    private final SolicitarTreinamentoUseCase casoDeUso;

    public TreinamentoController(SolicitarTreinamentoUseCase casoDeUso) {
        this.casoDeUso = casoDeUso;
    }

    public record PedidoTreinamento(String motivo) {
    }

    /** RNF03: so o gestor pede treino; o solicitante vem do token, nao do corpo da requisicao. */
    @PostMapping
    public ResponseEntity<SolicitacaoTreinamento> solicitar(Identidade identidade, @RequestBody PedidoTreinamento pedido) {
        identidade.exigirGestor();
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(casoDeUso.solicitar(identidade.login(), pedido.motivo()));
    }

    @GetMapping
    public List<SolicitacaoTreinamento> listar(Identidade identidade) {
        identidade.exigirGestor();
        return casoDeUso.listar();
    }

    @GetMapping("/{id}")
    public ResponseEntity<SolicitacaoTreinamento> buscar(Identidade identidade, @PathVariable UUID id) {
        identidade.exigirGestor();
        return ResponseEntity.of(casoDeUso.buscar(id));
    }
}
