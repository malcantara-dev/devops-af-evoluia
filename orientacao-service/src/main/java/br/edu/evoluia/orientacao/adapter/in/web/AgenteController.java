package br.edu.evoluia.orientacao.adapter.in.web;

import br.edu.evoluia.orientacao.application.port.in.OrientarComAgenteUseCase;
import br.edu.evoluia.orientacao.application.seguranca.Identidade;
import br.edu.evoluia.orientacao.domain.agente.Acompanhamento;
import br.edu.evoluia.orientacao.domain.agente.Escopo;
import br.edu.evoluia.orientacao.domain.agente.Ferramenta;
import br.edu.evoluia.orientacao.domain.agente.SessaoAgente;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** RF04: sessoes do agente de orientacao, consentimento e aprovacao humana das acoes. */
@RestController
@RequestMapping("/api/orientacao")
public class AgenteController {

    private final OrientarComAgenteUseCase casoDeUso;

    public AgenteController(OrientarComAgenteUseCase casoDeUso) {
        this.casoDeUso = casoDeUso;
    }

    public record PedidoSessao(@NotNull Long colaboradorId, @Size(max = 500) String objetivo,
                               Set<Escopo> consentimentos) {
    }

    /** Lista o que cada agente pode fazer, para a tela pedir o consentimento antes. */
    @GetMapping("/agentes/ferramentas")
    public List<Map<String, Object>> ferramentas() {
        return Arrays.stream(Ferramenta.values()).map(f -> Map.<String, Object>of(
                "ferramenta", f.name(), "agente", f.agente().name(), "escopo", f.escopo().name(),
                "descricaoEscopo", f.escopo().descricao(), "alteraDados", f.alteraDados(),
                "descricao", f.descricao())).toList();
    }

    @PostMapping("/agentes/sessoes")
    @ResponseStatus(HttpStatus.CREATED)
    public SessaoAgente iniciar(Identidade quem, @Valid @RequestBody PedidoSessao pedido) {
        return casoDeUso.iniciarSessao(quem, pedido.colaboradorId(), pedido.objetivo(),
                pedido.consentimentos() == null ? Set.of() : pedido.consentimentos());
    }

    @GetMapping("/agentes/sessoes")
    public List<SessaoAgente> sessoes(Identidade quem, @RequestParam Long colaboradorId) {
        return casoDeUso.sessoesDoColaborador(quem, colaboradorId);
    }

    @GetMapping("/agentes/sessoes/{id}")
    public SessaoAgente sessao(Identidade quem, @PathVariable UUID id) {
        return casoDeUso.buscar(quem, id);
    }

    @PostMapping("/agentes/sessoes/{id}/passos/{passo}/aprovar")
    public SessaoAgente aprovar(Identidade quem, @PathVariable UUID id, @PathVariable int passo) {
        return casoDeUso.aprovar(quem, id, passo);
    }

    @PostMapping("/agentes/sessoes/{id}/passos/{passo}/rejeitar")
    public SessaoAgente rejeitar(Identidade quem, @PathVariable UUID id, @PathVariable int passo) {
        return casoDeUso.rejeitar(quem, id, passo);
    }

    @GetMapping("/acompanhamentos")
    public List<Acompanhamento> acompanhamentos(Identidade quem, @RequestParam Long colaboradorId) {
        return casoDeUso.acompanhamentos(quem, colaboradorId);
    }
}
