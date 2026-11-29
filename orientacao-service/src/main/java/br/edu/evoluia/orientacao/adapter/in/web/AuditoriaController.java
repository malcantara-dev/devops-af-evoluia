package br.edu.evoluia.orientacao.adapter.in.web;

import br.edu.evoluia.orientacao.application.port.out.AuditoriaPort;
import br.edu.evoluia.orientacao.application.seguranca.AcessoNegadoException;
import br.edu.evoluia.orientacao.application.seguranca.GeradorDeTextoProtegido;
import br.edu.evoluia.orientacao.application.seguranca.Identidade;
import br.edu.evoluia.orientacao.domain.agente.RegistroAuditoria;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** RNF03: o gestor de desenvolvimento consulta tudo o que os agentes tentaram fazer. */
@RestController
@RequestMapping("/api/orientacao/auditoria")
public class AuditoriaController {

    private final AuditoriaPort auditoria;
    private final GeradorDeTextoProtegido llm;

    public AuditoriaController(AuditoriaPort auditoria, GeradorDeTextoProtegido llm) {
        this.auditoria = auditoria;
        this.llm = llm;
    }

    @GetMapping
    public Map<String, Object> registros(Identidade quem) {
        if (!quem.gestor()) {
            throw new AcessoNegadoException("Auditoria e exclusiva do gestor de desenvolvimento");
        }
        List<RegistroAuditoria> recentes = auditoria.recentes(100);
        return Map.of("registros", recentes,
                "protecaoLlm", Map.of("dadosPessoaisMascarados", llm.totalDadosMascarados(),
                        "instrucoesSuspeitasRemovidas", llm.totalInstrucoesRemovidas()));
    }
}
