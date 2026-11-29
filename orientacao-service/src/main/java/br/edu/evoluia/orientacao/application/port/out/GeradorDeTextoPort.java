package br.edu.evoluia.orientacao.application.port.out;

import java.util.Optional;

/**
 * Porta para o modelo de linguagem (o "G" do RAG). O caso de uso nao conhece Spring AI, OpenAI nem
 * Gemini: so pede uma resposta estruturada. Vazio significa LLM indisponivel ou nao configurado.
 */
public interface GeradorDeTextoPort {

    <T> Optional<T> gerar(String instrucoesDoSistema, String pedido, Class<T> formato);

    boolean disponivel();
}
