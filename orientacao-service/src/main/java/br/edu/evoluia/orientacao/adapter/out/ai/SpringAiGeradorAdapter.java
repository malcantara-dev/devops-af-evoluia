package br.edu.evoluia.orientacao.adapter.out.ai;

import br.edu.evoluia.orientacao.application.port.out.GeradorDeTextoPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/**
 * Adapter Spring AI. Usa o starter OpenAI apontando para qualquer API compativel: no compose
 * aponta para o Gemini (endpoint OpenAI-compatible do Google). Trocar de provedor e so configuracao.
 * A saida e estruturada: o Spring AI gera o JSON Schema do record e converte a resposta.
 */
@Component
public class SpringAiGeradorAdapter implements GeradorDeTextoPort {

    private static final Logger log = LoggerFactory.getLogger(SpringAiGeradorAdapter.class);
    private static final Set<String> CHAVES_VAZIAS = Set.of("", "sem-chave", "placeholder", "coloque-sua-chave-aqui");

    private final ChatClient chat;
    private final boolean configurado;

    public SpringAiGeradorAdapter(ChatClient.Builder construtor, @Value("${spring.ai.openai.api-key:}") String chave) {
        this.chat = construtor.build();
        this.configurado = !CHAVES_VAZIAS.contains(chave == null ? "" : chave.strip());
    }

    @Override
    public boolean disponivel() {
        return configurado;
    }

    @Override
    public <T> Optional<T> gerar(String instrucoesDoSistema, String pedido, Class<T> formato) {
        if (!configurado) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(chat.prompt().system(instrucoesDoSistema).user(pedido).call().entity(formato));
        } catch (RuntimeException e) {
            log.warn("LLM indisponivel ou resposta invalida, usando fallback: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
