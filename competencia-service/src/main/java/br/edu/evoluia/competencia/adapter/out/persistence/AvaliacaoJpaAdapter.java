package br.edu.evoluia.competencia.adapter.out.persistence;

import br.edu.evoluia.competencia.application.port.out.AvaliacaoRepositorioPort;
import br.edu.evoluia.competencia.domain.AvaliacaoCompetencia;
import br.edu.evoluia.competencia.domain.Classificacao;
import br.edu.evoluia.competencia.domain.ResultadoAvaliacao;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Unico lugar que traduz a tabela avaliacoes para o dominio (e vice-versa). */
@Component
public class AvaliacaoJpaAdapter implements AvaliacaoRepositorioPort {

    private final AvaliacaoJpaRepository repositorio;
    private final ObjectMapper json;

    public AvaliacaoJpaAdapter(AvaliacaoJpaRepository repositorio, ObjectMapper json) {
        this.repositorio = repositorio;
        this.json = json;
    }

    @Override
    @Transactional
    public ResultadoAvaliacao salvar(ResultadoAvaliacao r) {
        AvaliacaoEntity e = AvaliacaoEntity.nova();
        AvaliacaoCompetencia a = r.avaliacao();
        e.setColaboradorId(r.colaboradorId());
        e.setMesesExperiencia(a.mesesExperiencia());
        e.setCursosConcluidos(a.cursosConcluidos());
        e.setMediaAvaliacoes(a.mediaAvaliacoes());
        e.setHorasEstudoSemana(a.horasEstudoSemana());
        e.setNotaTesteTecnico(a.notaTesteTecnico());
        e.setConheceRest(a.conheceRest());
        e.setConheceBancoDados(a.conheceBancoDados());
        e.setNivel(r.classificacao().nivel());
        e.setConfianca(r.classificacao().confianca());
        e.setProbabilidadesJson(escrever(r.classificacao().probabilidades()));
        e.setVersaoModelo(r.classificacao().versaoModelo());
        e.setAvaliadoEm(r.avaliadoEm());
        e.setLatenciaMs(r.latenciaMs());
        return paraDominio(repositorio.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultadoAvaliacao> listarPorColaborador(Long colaboradorId) {
        return repositorio.findByColaboradorIdOrderByIdDesc(colaboradorId).stream().map(this::paraDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResultadoAvaliacao> ultimaDoColaborador(Long colaboradorId) {
        return repositorio.findFirstByColaboradorIdOrderByIdDesc(colaboradorId).map(this::paraDominio);
    }

    private ResultadoAvaliacao paraDominio(AvaliacaoEntity e) {
        AvaliacaoCompetencia avaliacao = new AvaliacaoCompetencia(e.getMesesExperiencia(), e.getCursosConcluidos(),
                e.getMediaAvaliacoes(), e.getHorasEstudoSemana(), e.getNotaTesteTecnico(), e.isConheceRest(),
                e.isConheceBancoDados());
        Classificacao classificacao = new Classificacao(e.getNivel(), e.getConfianca(), ler(e.getProbabilidadesJson()),
                e.getVersaoModelo());
        return new ResultadoAvaliacao(e.getId(), e.getColaboradorId(), avaliacao, classificacao, e.getAvaliadoEm(),
                e.getLatenciaMs());
    }

    private String escrever(Map<String, Double> probabilidades) {
        try {
            return json.writeValueAsString(probabilidades);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private Map<String, Double> ler(String texto) {
        try {
            return texto == null ? Map.of() : json.readValue(texto, new TypeReference<>() { });
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }
}
