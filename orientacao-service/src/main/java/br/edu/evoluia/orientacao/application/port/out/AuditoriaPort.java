package br.edu.evoluia.orientacao.application.port.out;

import br.edu.evoluia.orientacao.domain.agente.RegistroAuditoria;

import java.util.List;

public interface AuditoriaPort {

    void registrar(RegistroAuditoria registro);

    List<RegistroAuditoria> recentes(int quantidade);
}
