package br.edu.evoluia.competencia.config;

import br.edu.evoluia.competencia.application.port.in.ClassificarCompetenciaUseCase;
import br.edu.evoluia.competencia.application.port.in.SolicitarTreinamentoUseCase;
import br.edu.evoluia.competencia.application.port.out.AvaliacaoRepositorioPort;
import br.edu.evoluia.competencia.application.port.out.ClassificadorDeCompetenciaPort;
import br.edu.evoluia.competencia.application.port.out.PublicadorDeTreinamentoPort;
import br.edu.evoluia.competencia.application.port.out.SolicitacaoTreinamentoRepositorioPort;
import br.edu.evoluia.competencia.application.service.ClassificacaoService;
import br.edu.evoluia.competencia.application.service.TreinamentoService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/** Liga os casos de uso (Java puro) aos adapters. E o unico ponto que conhece os dois lados. */
@Configuration
@EnableScheduling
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

    @Bean
    SolicitarTreinamentoUseCase solicitarTreinamento(SolicitacaoTreinamentoRepositorioPort repositorio,
                                                     PublicadorDeTreinamentoPort publicador, Clock relogio) {
        return new TreinamentoService(repositorio, publicador, relogio);
    }
}
