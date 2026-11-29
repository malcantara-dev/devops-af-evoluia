package br.edu.evoluia.orientacao.adapter.out.persistence;

import br.edu.evoluia.orientacao.application.port.out.SessaoAgenteRepositorioPort;
import br.edu.evoluia.orientacao.domain.ModoGeracao;
import br.edu.evoluia.orientacao.domain.agente.Acompanhamento;
import br.edu.evoluia.orientacao.domain.agente.Escopo;
import br.edu.evoluia.orientacao.domain.agente.Ferramenta;
import br.edu.evoluia.orientacao.domain.agente.PassoPlano;
import br.edu.evoluia.orientacao.domain.agente.SessaoAgente;
import br.edu.evoluia.orientacao.domain.agente.StatusPasso;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
public class SessaoAgenteJpaAdapter implements SessaoAgenteRepositorioPort {

    /** Fotografia serializavel do agregado (o dominio nao conhece Jackson). */
    record PassoJson(int numero, Ferramenta ferramenta, Map<String, String> argumentos, String justificativa,
                     StatusPasso status, String resultado) {
    }

    record SessaoJson(UUID id, Long colaboradorId, String objetivo, Set<Escopo> consentimentos, Instant criadaEm,
                      String mensagem, ModoGeracao modo, List<PassoJson> passos) {
    }

    private final SessaoAgenteJpaRepository sessoes;
    private final AcompanhamentoJpaRepository acompanhamentos;
    private final ObjectMapper json;

    public SessaoAgenteJpaAdapter(SessaoAgenteJpaRepository sessoes, AcompanhamentoJpaRepository acompanhamentos,
                                  ObjectMapper json) {
        this.sessoes = sessoes;
        this.acompanhamentos = acompanhamentos;
        this.json = json;
    }

    @Override
    @Transactional
    public SessaoAgente salvar(SessaoAgente s) {
        String texto = escrever(s);
        SessaoAgenteEntity entidade = sessoes.findById(s.getId())
                .orElseGet(() -> new SessaoAgenteEntity(s.getId(), s.getColaboradorId(), s.getCriadaEm(), texto));
        entidade.setJson(texto);
        sessoes.save(entidade);
        return s;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SessaoAgente> buscar(UUID id) {
        return sessoes.findById(id).map(e -> ler(e.getJson()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SessaoAgente> listarPorColaborador(Long colaboradorId) {
        return sessoes.findTop20ByColaboradorIdOrderByCriadaEmDesc(colaboradorId).stream()
                .map(e -> ler(e.getJson())).toList();
    }

    @Override
    @Transactional
    public Acompanhamento salvarAcompanhamento(Acompanhamento a) {
        acompanhamentos.save(new AcompanhamentoEntity(a.id(), a.colaboradorId(), a.data(), a.meta(), a.sessaoId(),
                a.criadoEm()));
        return a;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Acompanhamento> acompanhamentosDoColaborador(Long colaboradorId) {
        return acompanhamentos.findByColaboradorIdOrderByDataAsc(colaboradorId).stream()
                .map(e -> new Acompanhamento(e.getId(), e.getColaboradorId(), e.getData(), e.getMeta(), e.getSessaoId(),
                        e.getCriadoEm()))
                .toList();
    }

    private String escrever(SessaoAgente s) {
        List<PassoJson> passos = s.getPassos().stream().map(p -> new PassoJson(p.getNumero(), p.getFerramenta(),
                p.getArgumentos(), p.getJustificativa(), p.getStatus(), p.getResultado())).toList();
        try {
            return json.writeValueAsString(new SessaoJson(s.getId(), s.getColaboradorId(), s.getObjetivo(),
                    s.getConsentimentos(), s.getCriadaEm(), s.getMensagem(), s.getModo(), passos));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private SessaoAgente ler(String texto) {
        try {
            SessaoJson j = json.readValue(texto, SessaoJson.class);
            List<PassoPlano> passos = j.passos().stream().map(p -> new PassoPlano(p.numero(), p.ferramenta(),
                    p.argumentos(), p.justificativa(), p.status(), p.resultado())).toList();
            return new SessaoAgente(j.id(), j.colaboradorId(), j.objetivo(), j.consentimentos(), j.criadaEm(),
                    j.mensagem(), j.modo(), passos);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sessao do agente corrompida", e);
        }
    }
}
