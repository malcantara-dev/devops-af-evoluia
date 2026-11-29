package br.edu.evoluia.competencia.application.service;

import br.edu.evoluia.competencia.application.port.in.SolicitarTreinamentoUseCase;
import br.edu.evoluia.competencia.application.port.out.PublicadorDeTreinamentoPort;
import br.edu.evoluia.competencia.application.port.out.SolicitacaoTreinamentoRepositorioPort;
import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Caso de uso do RNF02 com o padrao Outbox: 1) grava a solicitacao; 2) tenta publicar no broker;
 * 3) se o broker nao confirmar, a solicitacao fica RECEBIDA e o republicador tenta de novo depois.
 * O ML pode estar fora do ar o tempo todo: a mensagem fica duravel na fila esperando o worker.
 */
public class TreinamentoService implements SolicitarTreinamentoUseCase {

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

    private SolicitacaoTreinamento tentarPublicar(SolicitacaoTreinamento solicitacao) {
        solicitacao.registrarTentativaDePublicacao(relogio.instant());
        if (publicador.publicar(solicitacao)) {
            solicitacao.marcarNaFila(relogio.instant());
        }
        return repositorio.salvar(solicitacao);
    }
}
