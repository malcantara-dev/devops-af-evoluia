package br.edu.evoluia.orientacao.adapter.out.persistence;

import br.edu.evoluia.orientacao.application.port.out.AuditoriaPort;
import br.edu.evoluia.orientacao.domain.agente.RegistroAuditoria;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class AuditoriaJpaAdapter implements AuditoriaPort {

    private final RegistroAuditoriaJpaRepository repositorio;

    public AuditoriaJpaAdapter(RegistroAuditoriaJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Transacao propria: a auditoria fica gravada mesmo se a operacao auditada falhar depois. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(RegistroAuditoria r) {
        repositorio.save(new RegistroAuditoriaEntity(r.id(), r.quando(), r.login(), r.papel(), r.colaboradorId(),
                r.sessaoId(), r.ferramenta(), r.decisao(), r.motivo()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistroAuditoria> recentes(int quantidade) {
        return repositorio.findAll(PageRequest.of(0, quantidade, Sort.by(Sort.Direction.DESC, "quando"))).stream()
                .map(e -> new RegistroAuditoria(e.getId(), e.getQuando(), e.getLogin(), e.getPapel(), e.getColaboradorId(),
                        e.getSessaoId(), e.getFerramenta(), e.getDecisao(), e.getMotivo()))
                .toList();
    }
}
