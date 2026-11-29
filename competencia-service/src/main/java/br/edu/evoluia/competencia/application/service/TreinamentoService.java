package br.edu.evoluia.competencia.application.service;

import br.edu.evoluia.competencia.application.port.in.AcompanharTreinamentoUseCase;
import br.edu.evoluia.competencia.application.port.in.SolicitarTreinamentoUseCase;
import br.edu.evoluia.competencia.application.port.out.PublicadorDeTreinamentoPort;
import br.edu.evoluia.competencia.application.port.out.SolicitacaoTreinamentoRepositorioPort;
import br.edu.evoluia.competencia.domain.EventoTreinamento;
import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Caso de uso do RNF02 com o padrao Outbox: 1) grava a solicitacao; 2) tenta publicar no broker;
 * 3) se o broker nao confirmar, a solicitacao fica RECEBIDA e o republicador tenta de novo depois.
 * O ML pode estar fora do ar o tempo todo: a mensagem fica duravel na fila esperando o worker.
 * Tambem registra o andamento informado pelo worker (RF05).
 */
public class TreinamentoService implements SolicitarTreinamentoUseCase, AcompanharTreinamentoUseCase {

    static final int SEMENTE_PADRAO = 42;

    private final SolicitacaoTreinamentoRepositorioPort repositorio;
    private final PublicadorDeTreinamentoPort publicador;
    private final Clock relogio;

    public TreinamentoService(SolicitacaoTreinamentoRepositorioPort repositorio, PublicadorDeTreinamentoPort publicador,
                              Clock relogio) {
        this.repositorio = repositorio;
        this.publicador = publicador;
        this.relogio = relogio;
    }

    @Override
    public SolicitacaoTreinamento solicitar(String solicitante, String motivo) {
        SolicitacaoTreinamento solicitacao = repositorio.salvar(
                SolicitacaoTreinamento.nova(solicitante, motivo, SEMENTE_PADRAO, relogio.instant()));
        return tentarPublicar(solicitacao);
    }

    @Override
    public int republicarPendentes() {
        int publicadas = 0;
        for (SolicitacaoTreinamento pendente : repositorio.aguardandoPublicacao()) {
            if (!tentarPublicar(pendente).aguardandoPublicacao()) {
                publicadas++;
            }
        }
        return publicadas;
    }

    @Override
    public List<SolicitacaoTreinamento> listar() {
        return repositorio.listarRecentes();
    }

    @Override
    public Optional<SolicitacaoTreinamento> buscar(UUID id) {
        return repositorio.buscar(id);
    }

    @Override
    public boolean registrarEvento(EventoTreinamento evento) {
        Optional<SolicitacaoTreinamento> solicitacao = repositorio.buscar(evento.jobId());
        if (solicitacao.isEmpty() || !solicitacao.get().aplicar(evento)) {
            return false;
        }
        repositorio.salvarAndamento(solicitacao.get());
        return true;
    }

    private SolicitacaoTreinamento tentarPublicar(SolicitacaoTreinamento solicitacao) {
        repositorio.registrarTentativa(solicitacao.getId(), relogio.instant());
        if (publicador.publicar(solicitacao)) {
            // So muda para NA_FILA se ainda estiver RECEBIDA: o worker pode ter sido mais rapido.
            repositorio.marcarNaFila(solicitacao.getId(), relogio.instant());
        }
        return repositorio.buscar(solicitacao.getId()).orElseThrow();
    }
}
