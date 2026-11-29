package br.edu.evoluia.orientacao.application.seguranca;

import br.edu.evoluia.orientacao.application.port.out.AuditoriaPort;
import br.edu.evoluia.orientacao.application.service.PoliticaDeConsentimento;
import br.edu.evoluia.orientacao.application.service.PoliticaDeConsentimento.Decisao;
import br.edu.evoluia.orientacao.application.service.PoliticaDeConsentimento.Resultado;
import br.edu.evoluia.orientacao.domain.agente.Ferramenta;
import br.edu.evoluia.orientacao.domain.agente.RegistroAuditoria;
import br.edu.evoluia.orientacao.domain.agente.SessaoAgente;

import java.time.Clock;
import java.util.UUID;

/**
 * RNF03 - controle de acesso dos agentes as informacoes e ferramentas. E o ponto de decisao que
 * fica FORA do LLM: o modelo so propoe; aqui se decide pelo papel, pela posse do dado e pelo
 * consentimento. Toda decisao vai para a trilha de auditoria.
 */
public class GuardiaoDeFerramentas {

    private final PoliticaDeConsentimento consentimento;
    private final AuditoriaPort auditoria;
    private final Clock relogio;

    public GuardiaoDeFerramentas(PoliticaDeConsentimento consentimento, AuditoriaPort auditoria, Clock relogio) {
        this.consentimento = consentimento;
        this.auditoria = auditoria;
        this.relogio = relogio;
    }

    public Resultado avaliar(Identidade quem, SessaoAgente sessao, Ferramenta ferramenta) {
        Resultado resultado = decidir(quem, sessao, ferramenta);
        registrar(quem, sessao, ferramenta, resultado.decisao().name(), resultado.motivo());
        return resultado;
    }

    /** Aprovar ou rejeitar uma acao e decisao do dono do dado, nunca de outra pessoa. */
    public void exigirDonoParaDecidir(Identidade quem, SessaoAgente sessao, Ferramenta ferramenta) {
        if (!quem.donoDe(sessao.getColaboradorId())) {
            registrar(quem, sessao, ferramenta, "NEGADA", "Somente o proprio colaborador aprova acoes sobre os seus dados");
            throw new AcessoNegadoException("Somente o proprio colaborador aprova acoes sobre os seus dados");
        }
    }

    public void registrarDecisaoHumana(Identidade quem, SessaoAgente sessao, Ferramenta ferramenta, String decisao,
                                       String detalhe) {
        registrar(quem, sessao, ferramenta, decisao, detalhe);
    }

    private Resultado decidir(Identidade quem, SessaoAgente sessao, Ferramenta ferramenta) {
        if (quem.papel() == Identidade.Papel.SERVICO) {
            return new Resultado(Decisao.NEGADA, "Chamadas entre servicos nao acionam ferramentas de agente");
        }
        if (quem.gestor() && ferramenta.alteraDados()) {
            return new Resultado(Decisao.NEGADA, "O gestor pode consultar, mas so o colaborador autoriza alteracoes");
        }
        if (!quem.gestor() && !quem.donoDe(sessao.getColaboradorId())) {
            return new Resultado(Decisao.NEGADA, "Agente nao pode acessar dados de outro colaborador");
        }
        return consentimento.avaliar(sessao, ferramenta);
    }

    private void registrar(Identidade quem, SessaoAgente sessao, Ferramenta ferramenta, String decisao, String motivo) {
        auditoria.registrar(new RegistroAuditoria(UUID.randomUUID(), relogio.instant(), quem.login(), quem.papel().name(),
                sessao.getColaboradorId(), sessao.getId(), ferramenta, decisao, motivo));
    }
}
