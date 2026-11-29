package br.edu.evoluia.competencia.application.port.out;

import br.edu.evoluia.competencia.domain.AvaliacaoCompetencia;
import br.edu.evoluia.competencia.domain.Classificacao;

import java.util.Map;

/**
 * Porta de saida para o modelo de ML. O caso de uso nao sabe que do outro lado existe um FastAPI:
 * trocar o modelo (ou o protocolo) muda so o adapter.
 */
public interface ClassificadorDeCompetenciaPort {

    Classificacao classificar(AvaliacaoCompetencia avaliacao);

    Map<String, Object> modeloAtual();
}
