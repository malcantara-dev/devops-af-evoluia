package br.edu.evoluia.competencia.adapter.out.persistence;

import br.edu.evoluia.competencia.application.port.out.SolicitacaoTreinamentoRepositorioPort;
import br.edu.evoluia.competencia.domain.SolicitacaoTreinamento;
import br.edu.evoluia.competencia.domain.StatusTreinamento;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class SolicitacaoTreinamentoJpaAdapter implements SolicitacaoTreinamentoRepositorioPort {

    private final SolicitacaoTreinamentoJpaRepository repositorio;

    public SolicitacaoTreinamentoJpaAdapter(SolicitacaoTreinamentoJpaRepository repositorio) {
        this.repositorio = repositorio;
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
        return repositorio.findById(id).map(this::paraDominio);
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
        return new SolicitacaoTreinamento(e.getId(), e.getSolicitante(), e.getMotivo(), e.getSemente(),
                e.getCriadaEm(), e.getStatus(), e.getAtualizadaEm(), e.getTentativasDePublicacao());
    }
}
