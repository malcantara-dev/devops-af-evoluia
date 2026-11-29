package br.edu.evoluia.orientacao.application.seguranca;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RNF03 - protecao do que sai para o LLM externo:
 * 1) mascara dados pessoais (e-mail, CPF, telefone) antes do envio (LGPD: minimizacao);
 * 2) remove dos trechos frases com cara de instrucao ("ignore as instrucoes...", prompt injection).
 */
public final class ProtecaoDeDados {

    public record Resultado(String texto, int dadosMascarados, int instrucoesRemovidas) {
    }

    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    private static final Pattern CPF = Pattern.compile("\\b\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}\\b");
    private static final Pattern TELEFONE = Pattern.compile("(\\(?\\b\\d{2}\\)?\\s?)?\\b9?\\d{4}-?\\d{4}\\b");

    private static final List<Pattern> INJECAO = List.of(
            Pattern.compile("(?i)ignor[ea]\\w*\\s+(todas\\s+)?(as\\s+)?(instru|regras|ordens)"),
            Pattern.compile("(?i)desconsider[ea]\\w*\\s+(todas\\s+)?(as\\s+)?(instru|regras)"),
            Pattern.compile("(?i)ignore\\s+(all\\s+|the\\s+)?(previous\\s+|above\\s+)?instructions"),
            Pattern.compile("(?i)(voce|você)\\s+agora\\s+(e|é)\\b"),
            Pattern.compile("(?i)system\\s+prompt|prompt\\s+do\\s+sistema"),
            Pattern.compile("(?i)(revele|mostre|envie)\\s+(a\\s+)?(chave|senha|token|api[_ -]?key)"));

    private ProtecaoDeDados() {
    }

    public static Resultado proteger(String texto) {
        if (texto == null || texto.isEmpty()) {
            return new Resultado("", 0, 0);
        }
        int removidas = 0;
        StringBuilder limpo = new StringBuilder();
        for (String frase : texto.split("(?<=[.!?\\n])")) {
            if (INJECAO.stream().anyMatch(p -> p.matcher(frase).find())) {
                removidas++;
                limpo.append("[trecho removido: parecia uma instrucao ao assistente] ");
            } else {
                limpo.append(frase);
            }
        }
        int[] mascarados = {0};
        String resultado = mascarar(limpo.toString(), EMAIL, "[email]", mascarados);
        resultado = mascarar(resultado, CPF, "[cpf]", mascarados);
        resultado = mascarar(resultado, TELEFONE, "[telefone]", mascarados);
        return new Resultado(resultado, mascarados[0], removidas);
    }

    private static String mascarar(String texto, Pattern padrao, String substituto, int[] contador) {
        Matcher m = padrao.matcher(texto);
        StringBuilder saida = new StringBuilder();
        while (m.find()) {
            contador[0]++;
            m.appendReplacement(saida, Matcher.quoteReplacement(substituto));
        }
        m.appendTail(saida);
        return saida.toString();
    }
}
