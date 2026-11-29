package br.edu.evoluia.orientacao.config;

import br.edu.evoluia.orientacao.application.port.in.OrientarComAgenteUseCase;
import br.edu.evoluia.orientacao.application.port.in.RecomendarCursosUseCase;
import br.edu.evoluia.orientacao.application.port.out.BuscaDocumentosPort;
import br.edu.evoluia.orientacao.application.port.out.CatalogoCursosPort;
import br.edu.evoluia.orientacao.application.port.out.GeradorDeTextoPort;
import br.edu.evoluia.orientacao.application.port.out.MatriculasPort;
import br.edu.evoluia.orientacao.application.port.out.NivelCompetenciaPort;
import br.edu.evoluia.orientacao.application.port.out.SessaoAgenteRepositorioPort;
import br.edu.evoluia.orientacao.application.service.AgenteCoordenadorService;
import br.edu.evoluia.orientacao.application.service.PoliticaDeConsentimento;
import br.edu.evoluia.orientacao.application.service.RecomendacaoService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class CasosDeUsoConfig {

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
    OrientarComAgenteUseCase agenteCoordenador(NivelCompetenciaPort niveis, MatriculasPort matriculas,
                                               RecomendarCursosUseCase rag, GeradorDeTextoPort llm,
                                               SessaoAgenteRepositorioPort repositorio,
                                               PoliticaDeConsentimento politica, Clock relogio) {
        return new AgenteCoordenadorService(niveis, matriculas, rag, llm, repositorio, politica, relogio);
    }
}
