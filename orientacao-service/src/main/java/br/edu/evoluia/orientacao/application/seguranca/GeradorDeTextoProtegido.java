package br.edu.evoluia.orientacao.application.seguranca;

import br.edu.evoluia.orientacao.application.port.out.GeradorDeTextoPort;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

/**
 * Decorator da porta do LLM: todo pedido passa pela ProtecaoDeDados antes de sair da empresa.
 * Assim nenhum caso de uso (RAG ou agente) consegue mandar dado pessoal ao provedor por descuido.
 */
public class GeradorDeTextoProtegido implements GeradorDeTextoPort {

    private static final Logger LOG = Logger.getLogger(GeradorDeTextoProtegido.class.getName());

    private final GeradorDeTextoPort llm;
    private final AtomicLong dadosMascarados = new AtomicLong();
    private final AtomicLong instrucoesRemovidas = new AtomicLong();

    public GeradorDeTextoProtegido(GeradorDeTextoPort llm) {
        this.llm = llm;
    }

    @Override
    public <T> Optional<T> gerar(String instrucoesDoSistema, String pedido, Class<T> formato) {
        ProtecaoDeDados.Resultado protegido = ProtecaoDeDados.proteger(pedido);
        if (protegido.dadosMascarados() > 0 || protegido.instrucoesRemovidas() > 0) {
            dadosMascarados.addAndGet(protegido.dadosMascarados());
            instrucoesRemovidas.addAndGet(protegido.instrucoesRemovidas());
            LOG.info("RNF03: " + protegido.dadosMascarados() + " dado(s) pessoal(is) mascarado(s) e "
                    + protegido.instrucoesRemovidas() + " instrucao(oes) suspeita(s) removida(s) antes do LLM");
        }
        return llm.gerar(instrucoesDoSistema, protegido.texto(), formato);
    }

    @Override
    public boolean disponivel() {
        return llm.disponivel();
    }

    public long totalDadosMascarados() {
        return dadosMascarados.get();
    }

    public long totalInstrucoesRemovidas() {
        return instrucoesRemovidas.get();
    }
}
