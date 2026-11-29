package br.edu.evoluia.competencia.config;

import br.edu.evoluia.competencia.application.port.in.ClassificarCompetenciaUseCase;
import br.edu.evoluia.competencia.application.port.out.AvaliacaoRepositorioPort;
import br.edu.evoluia.competencia.application.port.out.ClassificadorDeCompetenciaPort;
import br.edu.evoluia.competencia.application.service.ClassificacaoService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Liga os casos de uso (Java puro) aos adapters. E o unico ponto que conhece os dois lados. */
@Configuration
public class CasosDeUsoConfig {

    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }

    @Bean
    ClassificarCompetenciaUseCase classificarCompetencia(ClassificadorDeCompetenciaPort classificador,
                                                         AvaliacaoRepositorioPort repositorio, Clock relogio) {
        return new ClassificacaoService(classificador, repositorio, relogio);
    }
}
