package br.edu.evoluia.orientacao.config;

import br.edu.evoluia.orientacao.application.port.in.RecomendarCursosUseCase;
import br.edu.evoluia.orientacao.application.port.out.BuscaDocumentosPort;
import br.edu.evoluia.orientacao.application.port.out.CatalogoCursosPort;
import br.edu.evoluia.orientacao.application.port.out.GeradorDeTextoPort;
import br.edu.evoluia.orientacao.application.port.out.NivelCompetenciaPort;
import br.edu.evoluia.orientacao.application.service.RecomendacaoService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CasosDeUsoConfig {

    @Bean
    RecomendarCursosUseCase recomendarCursos(NivelCompetenciaPort niveis, BuscaDocumentosPort documentos,
                                             CatalogoCursosPort catalogo, GeradorDeTextoPort llm) {
        return new RecomendacaoService(niveis, documentos, catalogo, llm);
    }
}
