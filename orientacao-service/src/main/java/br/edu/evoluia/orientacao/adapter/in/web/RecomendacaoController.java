package br.edu.evoluia.orientacao.adapter.in.web;

import br.edu.evoluia.orientacao.application.port.in.RecomendarCursosUseCase;
import br.edu.evoluia.orientacao.application.seguranca.Identidade;
import br.edu.evoluia.orientacao.domain.Recomendacao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orientacao")
public class RecomendacaoController {

    private final RecomendarCursosUseCase casoDeUso;

    public RecomendacaoController(RecomendarCursosUseCase casoDeUso) {
        this.casoDeUso = casoDeUso;
    }

    public record PedidoRecomendacao(@NotNull Long colaboradorId, @Size(max = 500) String objetivo) {
    }

    @PostMapping("/recomendacoes")
    public Recomendacao recomendar(Identidade quem, @Valid @RequestBody PedidoRecomendacao pedido) {
        quem.exigirAcessoAo(pedido.colaboradorId());
        return casoDeUso.recomendar(pedido.colaboradorId(), pedido.objetivo());
    }
}
