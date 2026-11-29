package br.edu.evoluia.competencia;

import br.edu.evoluia.competencia.application.port.out.PublicadorDeTreinamentoPort;
import br.edu.evoluia.competencia.application.port.out.SolicitacaoTreinamentoRepositorioPort;
import br.edu.evoluia.competencia.application.service.TreinamentoService;
import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;
import br.edu.evoluia.competencia.domain.StatusTreinamento;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** RNF02: o pedido de treinamento e aceito mesmo com o ML (ou o broker) fora do ar. */
class TreinamentoServiceTest {

    static class RepositorioEmMemoria implements SolicitacaoTreinamentoRepositorioPort {
        final Map<UUID, SolicitacaoTreinamento> itens = new LinkedHashMap<>();

        public SolicitacaoTreinamento salvar(SolicitacaoTreinamento s) {
            itens.put(s.getId(), s);
            return s;
        }

        public Optional<SolicitacaoTreinamento> buscar(UUID id) {
            return Optional.ofNullable(itens.get(id));
        }

        public List<SolicitacaoTreinamento> listarRecentes() {
            return new ArrayList<>(itens.values());
        }

        public List<SolicitacaoTreinamento> aguardandoPublicacao() {
            return itens.values().stream().filter(SolicitacaoTreinamento::aguardandoPublicacao).toList();
        }

        public void registrarTentativa(UUID id, Instant agora) {
            itens.get(id).registrarTentativaDePublicacao(agora);
        }

        public boolean marcarNaFila(UUID id, Instant agora) {
            boolean recebida = itens.get(id).aguardandoPublicacao();
            itens.get(id).marcarNaFila(agora);
            return recebida;
        }

        public void salvarAndamento(SolicitacaoTreinamento s) {
            itens.put(s.getId(), s);
        }
    }

    /** Broker que pode ser "desligado" no meio do teste. */
    static class BrokerControlavel implements PublicadorDeTreinamentoPort {
        boolean noAr;
        final List<UUID> recebidas = new ArrayList<>();

        public boolean publicar(SolicitacaoTreinamento s) {
            if (noAr) {
                recebidas.add(s.getId());
            }
            return noAr;
        }
    }

    final Clock relogio = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void comBrokerNoArASolicitacaoVaiDiretoParaAFila() {
        BrokerControlavel broker = new BrokerControlavel();
        broker.noAr = true;
        TreinamentoService service = new TreinamentoService(new RepositorioEmMemoria(), broker, relogio);

        SolicitacaoTreinamento s = service.solicitar("gestor", "novas avaliacoes do trimestre");

        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.NA_FILA);
        assertThat(broker.recebidas).containsExactly(s.getId());
    }

    @Test
    void comBrokerForaDoArOPedidoEAceitoEFicaNoOutbox() {
        BrokerControlavel broker = new BrokerControlavel();
        RepositorioEmMemoria repo = new RepositorioEmMemoria();
        TreinamentoService service = new TreinamentoService(repo, broker, relogio);

        SolicitacaoTreinamento s = service.solicitar("gestor", "retreino");

        assertThat(s.getStatus()).isEqualTo(StatusTreinamento.RECEBIDA);
        assertThat(repo.aguardandoPublicacao()).hasSize(1);
    }

    @Test
    void quandoOBrokerVoltaORepublicadorEsvaziaOOutbox() {
        BrokerControlavel broker = new BrokerControlavel();
        RepositorioEmMemoria repo = new RepositorioEmMemoria();
        TreinamentoService service = new TreinamentoService(repo, broker, relogio);
        service.solicitar("gestor", "a");
        service.solicitar("gestor", "b");

        assertThat(service.republicarPendentes()).isZero();
        broker.noAr = true;
        assertThat(service.republicarPendentes()).isEqualTo(2);

        assertThat(repo.aguardandoPublicacao()).isEmpty();
        assertThat(repo.listarRecentes()).allMatch(s -> s.getTentativasDePublicacao() == 3);
    }
}
