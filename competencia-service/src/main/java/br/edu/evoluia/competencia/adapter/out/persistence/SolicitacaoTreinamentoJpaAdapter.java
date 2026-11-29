package br.edu.evoluia.competencia.adapter.out.persistence;

import br.edu.evoluia.competencia.application.port.out.SolicitacaoTreinamentoRepositorioPort;
import br.edu.evoluia.competencia.domain.EventoTreinamento;
import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;
import br.edu.evoluia.competencia.domain.StatusTreinamento;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class SolicitacaoTreinamentoJpaAdapter implements SolicitacaoTreinamentoRepositorioPort {

    private final SolicitacaoTreinamentoJpaRepository repositorio;
    private final EventoTreinamentoJpaRepository eventos;

    public SolicitacaoTreinamentoJpaAdapter(SolicitacaoTreinamentoJpaRepository repositorio,
                                            EventoTreinamentoJpaRepository eventos) {
        this.repositorio = repositorio;
        this.eventos = eventos;
    }

    @Override
    @Transactional
    public SolicitacaoTreinamento salvar(SolicitacaoTreinamento s) {
        SolicitacaoTreinamentoEntity e = repositorio.findById(s.getId())
                .orElseGet(() -> new SolicitacaoTreinamentoEntity(s.getId()));
        e.setSolicitante(s.getSolicitante());
        e.setMotivo(s.getMotivo());
        e.setSemente(s.getSemente());
        e.setCriadaEm(s.getCriadaEm());
        e.setAtualizadaEm(s.getAtualizadaEm());
        e.setStatus(s.getStatus());
        e.setTentativasDePublicacao(s.getTentativasDePublicacao());
        return paraDominio(repositorio.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SolicitacaoTreinamento> buscar(UUID id) {
        return repositorio.findById(id).map(e -> {
            SolicitacaoTreinamento s = paraDominio(e);
            List<EventoTreinamento> historico = eventos.findBySolicitacaoIdOrderByIdAsc(id).stream()
                    .map(ev -> new EventoTreinamento(ev.getSolicitacaoId(), ev.getStatus(), ev.getProgresso(),
                            ev.getEtapa(), ev.getVersaoModelo(), ev.getAcuracia(), ev.getF1Macro(), ev.getMensagem(),
                            ev.getOcorridoEm()))
                    .toList();
            s.restaurarAndamento(e.getProgresso(), e.getEtapaAtual(), e.getVersaoModelo(), e.getAcuracia(),
                    e.getF1Macro(), e.getMensagem(), historico);
            return s;
        });
    }

    @Override
    @Transactional
    public void registrarTentativa(UUID id, Instant agora) {
        repositorio.registrarTentativa(id, agora);
    }

    @Override
    @Transactional
    public boolean marcarNaFila(UUID id, Instant agora) {
        return repositorio.marcarNaFila(id, agora, StatusTreinamento.RECEBIDA, StatusTreinamento.NA_FILA) == 1;
    }

    @Override
    @Transactional
    public void salvarAndamento(SolicitacaoTreinamento s) {
        SolicitacaoTreinamentoEntity e = repositorio.findById(s.getId()).orElseThrow();
        e.setStatus(s.getStatus());
        e.setAtualizadaEm(s.getAtualizadaEm());
        e.setProgresso(s.getProgresso());
        e.setEtapaAtual(s.getEtapaAtual());
        e.setVersaoModelo(s.getVersaoModelo());
        e.setAcuracia(s.getAcuracia());
        e.setF1Macro(s.getF1Macro());
        e.setMensagem(s.getMensagem());
        long jaGravados = eventos.countBySolicitacaoId(s.getId());
        s.getHistorico().stream().skip(jaGravados).forEach(ev -> eventos.save(new EventoTreinamentoEntity(
                s.getId(), ev.status(), ev.progresso(), ev.etapa(), ev.versaoModelo(), ev.acuracia(), ev.f1Macro(),
                ev.mensagem(), ev.ocorridoEm())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitacaoTreinamento> listarRecentes() {
        return repositorio.findTop50ByOrderByCriadaEmDesc().stream().map(this::paraDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitacaoTreinamento> aguardandoPublicacao() {
        return repositorio.findByStatusOrderByCriadaEmAsc(StatusTreinamento.RECEBIDA).stream()
                .map(this::paraDominio).toList();
    }

    private SolicitacaoTreinamento paraDominio(SolicitacaoTreinamentoEntity e) {
        SolicitacaoTreinamento s = new SolicitacaoTreinamento(e.getId(), e.getSolicitante(), e.getMotivo(),
                e.getSemente(), e.getCriadaEm(), e.getStatus(), e.getAtualizadaEm(), e.getTentativasDePublicacao());
        s.restaurarAndamento(e.getProgresso(), e.getEtapaAtual(), e.getVersaoModelo(), e.getAcuracia(),
                e.getF1Macro(), e.getMensagem(), List.of());
        return s;
    }
}
