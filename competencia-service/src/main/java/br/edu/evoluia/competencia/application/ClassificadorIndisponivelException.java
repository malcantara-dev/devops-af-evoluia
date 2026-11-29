package br.edu.evoluia.competencia.application;

/** O servico de ML nao respondeu dentro do tempo: a classificacao falha rapido em vez de travar. */
public class ClassificadorIndisponivelException extends RuntimeException {

    public ClassificadorIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
