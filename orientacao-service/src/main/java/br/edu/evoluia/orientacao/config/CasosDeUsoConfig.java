package br.edu.evoluia.orientacao.config;

import br.edu.evoluia.orientacao.application.port.in.OrientarComAgenteUseCase;
import br.edu.evoluia.orientacao.application.port.in.RecomendarCursosUseCase;
import br.edu.evoluia.orientacao.adapter.out.ai.SpringAiGeradorAdapter;
import br.edu.evoluia.orientacao.application.port.out.AuditoriaPort;
import br.edu.evoluia.orientacao.application.port.out.BuscaDocumentosPort;
import br.edu.evoluia.orientacao.application.port.out.CatalogoCursosPort;
import br.edu.evoluia.orientacao.application.port.out.GeradorDeTextoPort;
import br.edu.evoluia.orientacao.application.port.out.MatriculasPort;
import br.edu.evoluia.orientacao.application.port.out.NivelCompetenciaPort;
import br.edu.evoluia.orientacao.application.port.out.SessaoAgenteRepositorioPort;
import br.edu.evoluia.orientacao.application.seguranca.GeradorDeTextoProtegido;
import br.edu.evoluia.orientacao.application.seguranca.GuardiaoDeFerramentas;
import br.edu.evoluia.orientacao.application.service.AgenteCoordenadorService;
import br.edu.evoluia.orientacao.application.service.PoliticaDeConsentimento;
import br.edu.evoluia.orientacao.application.service.RecomendacaoService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Clock;

@Configuration
public class CasosDeUsoConfig {

    /** RNF03: todo uso do LLM passa pela protecao de dados (mascara PII e remove prompt injection). */
    @Bean
    @Primary
    GeradorDeTextoProtegido llmProtegido(SpringAiGeradorAdapter springAi) {
        return new GeradorDeTextoProtegido(springAi);
    }

    @Bean
    RecomendarCursosUseCase recomendarCursos(NivelCompetenciaPort niveis, BuscaDocumentosPort documentos,
                                             CatalogoCursosPort catalogo, GeradorDeTextoPort llm) {
        return new RecomendacaoService(niveis, documentos, catalogo, llm);
    }

    @Bean
    Clock relogio() {
        return Clock.systemDefaultZone();
    }

    @Bean
    PoliticaDeConsentimento politicaDeConsentimento() {
        return new PoliticaDeConsentimento();
    }

    @Bean
    GuardiaoDeFerramentas guardiaoDeFerramentas(PoliticaDeConsentimento politica, AuditoriaPort auditoria, Clock relogio) {
        return new GuardiaoDeFerramentas(politica, auditoria, relogio);
    }

    @Bean
    OrientarComAgenteUseCase agenteCoordenador(NivelCompetenciaPort niveis, MatriculasPort matriculas,
                                               RecomendarCursosUseCase rag, GeradorDeTextoPort llm,
                                               SessaoAgenteRepositorioPort repositorio,
                                               GuardiaoDeFerramentas guardiao, Clock relogio) {
        return new AgenteCoordenadorService(niveis, matriculas, rag, llm, repositorio, guardiao, relogio);
    }
}
