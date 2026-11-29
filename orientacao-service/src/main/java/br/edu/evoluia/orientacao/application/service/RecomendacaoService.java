package br.edu.evoluia.orientacao.application.service;

import br.edu.evoluia.orientacao.application.port.in.RecomendarCursosUseCase;
import br.edu.evoluia.orientacao.application.port.out.BuscaDocumentosPort;
import br.edu.evoluia.orientacao.application.port.out.CatalogoCursosPort;
import br.edu.evoluia.orientacao.application.port.out.GeradorDeTextoPort;
import br.edu.evoluia.orientacao.application.port.out.NivelCompetenciaPort;
import br.edu.evoluia.orientacao.domain.CursoCatalogo;
import br.edu.evoluia.orientacao.domain.CursoRecomendado;
import br.edu.evoluia.orientacao.domain.ModoGeracao;
import br.edu.evoluia.orientacao.domain.Recomendacao;
import br.edu.evoluia.orientacao.domain.TrechoDocumento;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Caso de uso do RF03 (RAG): 1) nivel do colaborador (ML, RF02); 2) recuperacao dos trechos
 * institucionais; 3) geracao pelo LLM restrita ao catalogo; 4) validacao anti-alucinacao.
 * Se o LLM falhar, a recomendacao continua saindo, de forma extrativa (modo FALLBACK).
 */
public class RecomendacaoService implements RecomendarCursosUseCase {

    static final int TRECHOS_RECUPERADOS = 5;
    static final int MAXIMO_DE_CURSOS = 3;

    /** Formato que pedimos ao LLM (saida estruturada, convertida pelo Spring AI). */
    public record RespostaLlm(String resumo, List<Item> cursos) {
        public record Item(Long cursoId, String justificativa, List<String> fontes) {
        }
    }

    private final NivelCompetenciaPort niveis;
    private final BuscaDocumentosPort documentos;
    private final CatalogoCursosPort catalogo;
    private final GeradorDeTextoPort llm;

    public RecomendacaoService(NivelCompetenciaPort niveis, BuscaDocumentosPort documentos,
                               CatalogoCursosPort catalogo, GeradorDeTextoPort llm) {
        this.niveis = niveis;
        this.documentos = documentos;
        this.catalogo = catalogo;
        this.llm = llm;
    }

    @Override
    public Recomendacao recomendar(Long colaboradorId, String objetivo) {
        String objetivoLimpo = objetivo == null ? "" : objetivo.strip();
        String nivel = niveis.nivelAtual(colaboradorId).orElse("NAO_AVALIADO");
        List<TrechoDocumento> trechos = documentos.buscar(consultaDeRecuperacao(nivel, objetivoLimpo), TRECHOS_RECUPERADOS);
        List<CursoCatalogo> cursos = catalogo.listar();

        if (trechos.isEmpty()) {
            return new Recomendacao(colaboradorId, nivel, objetivoLimpo,
                    "Nao encontrei nos documentos institucionais informacao suficiente para recomendar cursos.",
                    List.of(), List.of(), ModoGeracao.FALLBACK, "Nenhum trecho relevante recuperado");
        }

        String observacao = "LLM nao configurado (defina LLM_API_KEY): recomendacao extrativa dos documentos";
        if (llm.disponivel()) {
            var resposta = llm.gerar(PromptsDeOrientacao.SISTEMA_RECOMENDACAO,
                    PromptsDeOrientacao.pedidoDeRecomendacao(nivel, objetivoLimpo, cursos, trechos), RespostaLlm.class);
            if (resposta.isPresent()) {
                List<CursoRecomendado> validos = validarNoCatalogo(resposta.get(), cursos, trechos);
                if (!validos.isEmpty()) {
                    return new Recomendacao(colaboradorId, nivel, objetivoLimpo, resposta.get().resumo(), validos,
                            trechos, ModoGeracao.LLM, null);
                }
                observacao = "Resposta do LLM sem cursos validos do catalogo: recomendacao extrativa dos documentos";
            } else {
                observacao = "LLM indisponivel no momento: recomendacao extrativa dos documentos";
            }
        }
        return extrativa(colaboradorId, nivel, objetivoLimpo, cursos, trechos, observacao);
    }

    static String consultaDeRecuperacao(String nivel, String objetivo) {
        String nivelNosDocumentos = switch (nivel) {
            case "INICIANTE" -> "nivel iniciante trilha de fundamentos";
            case "INTERMEDIARIO" -> "nivel intermediario trilha de desenvolvimento de servicos";
            case "AVANCADO" -> "nivel avancado trilha de arquitetura e inteligencia artificial";
            default -> "cursos da trilha";
        };
        // O objetivo vem primeiro: e o que o colaborador quer; o nivel ajusta a trilha certa.
        return (objetivo + " " + nivelNosDocumentos).strip();
    }

    /** Anti-alucinacao: so passa curso que existe no catalogo; titulo vem do catalogo, nao do LLM. */
    private List<CursoRecomendado> validarNoCatalogo(RespostaLlm resposta, List<CursoCatalogo> cursos,
                                                     List<TrechoDocumento> trechos) {
        if (resposta.cursos() == null) {
            return List.of();
        }
        Map<Long, CursoCatalogo> porId = cursos.stream()
                .collect(Collectors.toMap(CursoCatalogo::id, Function.identity(), (a, b) -> a));
        List<String> referenciasValidas = trechos.stream().map(TrechoDocumento::referencia).toList();
        return resposta.cursos().stream()
                .filter(Objects::nonNull)
                .filter(item -> item.cursoId() != null && porId.containsKey(item.cursoId()))
                .map(item -> new CursoRecomendado(item.cursoId(), porId.get(item.cursoId()).titulo(),
                        item.justificativa(),
                        item.fontes() == null ? List.of()
                                : item.fontes().stream().filter(referenciasValidas::contains).toList()))
                .distinct()
                .limit(MAXIMO_DE_CURSOS)
                .toList();
    }

    /** Fallback: cursos do catalogo citados nos trechos mais relevantes, na ordem do ranking. */
    private Recomendacao extrativa(Long colaboradorId, String nivel, String objetivo, List<CursoCatalogo> cursos,
                                   List<TrechoDocumento> trechos, String observacao) {
        Map<Long, CursoRecomendado> escolhidos = new LinkedHashMap<>();
        for (TrechoDocumento trecho : trechos) {
            for (CursoCatalogo curso : cursos) {
                if (escolhidos.size() < MAXIMO_DE_CURSOS && !escolhidos.containsKey(curso.id())
                        && curso.citadoEm(trecho.texto())) {
                    escolhidos.put(curso.id(), new CursoRecomendado(curso.id(), curso.titulo(),
                            "Indicado em \"" + trecho.titulo() + "\" (secao " + trecho.secao() + ")",
                            List.of(trecho.referencia())));
                }
            }
        }
        List<CursoRecomendado> lista = new ArrayList<>(escolhidos.values());
        String resumo = lista.isEmpty()
                ? "Os documentos recuperados nao citam cursos do catalogo para este objetivo."
                : "Para o nivel " + nivel + ", os documentos institucionais indicam " + lista.size()
                  + " curso(s) do catalogo, na ordem de relevancia dos trechos recuperados.";
        return new Recomendacao(colaboradorId, nivel, objetivo, resumo, lista, trechos, ModoGeracao.FALLBACK, observacao);
    }
}
