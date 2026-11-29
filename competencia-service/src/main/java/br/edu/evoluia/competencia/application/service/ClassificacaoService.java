package br.edu.evoluia.competencia.application.service;

import br.edu.evoluia.competencia.application.port.in.ClassificarCompetenciaUseCase;
import br.edu.evoluia.competencia.application.port.out.AvaliacaoRepositorioPort;
import br.edu.evoluia.competencia.application.port.out.ClassificadorDeCompetenciaPort;
import br.edu.evoluia.competencia.domain.AvaliacaoCompetencia;
import br.edu.evoluia.competencia.domain.Classificacao;
import br.edu.evoluia.competencia.domain.ResultadoAvaliacao;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Caso de uso do RF02. Orquestra: avaliacao valida -> modelo de ML (porta) -> historico (porta).
 * Nao importa Spring Web, RestClient nem JPA; por isso e testado com dubles simples.
 */
public class ClassificacaoService implements ClassificarCompetenciaUseCase {

    private final ClassificadorDeCompetenciaPort classificador;
    private final AvaliacaoRepositorioPort repositorio;
    private final Clock relogio;

    public ClassificacaoService(ClassificadorDeCompetenciaPort classificador, AvaliacaoRepositorioPort repositorio,
                                Clock relogio) {
        this.classificador = classificador;
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    @Override
    public ResultadoAvaliacao classificar(Long colaboradorId, AvaliacaoCompetencia avaliacao) {
        if (colaboradorId == null || colaboradorId <= 0) {
            throw new IllegalArgumentException("colaboradorId e obrigatorio");
        }
        Instant inicio = relogio.instant();
        Classificacao classificacao = classificador.classificar(avaliacao);
        long latencia = relogio.millis() - inicio.toEpochMilli();
        return repositorio.salvar(new ResultadoAvaliacao(null, colaboradorId, avaliacao, classificacao, inicio, latencia));
    }

    @Override
    public List<ResultadoAvaliacao> historico(Long colaboradorId) {
        return repositorio.listarPorColaborador(colaboradorId);
    }

    @Override
    public Optional<ResultadoAvaliacao> nivelAtual(Long colaboradorId) {
        return repositorio.ultimaDoColaborador(colaboradorId);
    }
}
