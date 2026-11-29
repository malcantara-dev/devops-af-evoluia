"""RF03 - Recuperacao (o "R" do RAG) sobre os documentos institucionais.

Os documentos ficam em ia-service/documentos/*.md e sao quebrados em trechos por secao (##).
A busca usa BM25, o ranqueamento lexical classico dos buscadores: e deterministico, roda sem GPU
e sem custo de API (RNF05). A geracao do texto fica no orientacao-service, com Spring AI.
"""
import math
import os
import re
import unicodedata
from collections import Counter
from pathlib import Path

PASTA_PADRAO = Path(os.getenv("DOCUMENTOS_DIR", Path(__file__).resolve().parent.parent / "documentos"))

PALAVRAS_VAZIAS = {
    "a", "o", "as", "os", "de", "da", "do", "das", "dos", "e", "em", "na", "no", "nas", "nos", "para",
    "por", "com", "um", "uma", "uns", "umas", "que", "como", "qual", "quais", "eu", "meu", "minha", "se",
    "ao", "aos", "ou", "mais", "ja", "sao", "ser", "esta", "este", "isso", "pelo", "pela", "seu", "sua",
    "deve", "devem", "pode", "podem", "quero", "preciso", "sobre", "ate", "cada", "sem", "tem",
}


def normalizar(texto: str) -> list[str]:
    sem_acento = unicodedata.normalize("NFKD", texto).encode("ascii", "ignore").decode().lower()
    palavras = re.findall(r"[a-z0-9]+", sem_acento)
    return [radical(p) for p in palavras if p not in PALAVRAS_VAZIAS and len(p) > 1]


def radical(palavra: str) -> str:
    """Stemming bem simples para o portugues: aproxima plural e genero (cursos ~ curso)."""
    for sufixo in ("coes", "cao", "mente", "s"):
        if len(palavra) > 4 and palavra.endswith(sufixo):
            return palavra[: -len(sufixo)]
    return palavra


def carregar_trechos(pasta: Path = None) -> list[dict]:
    pasta = pasta or PASTA_PADRAO
    trechos = []
    for arquivo in sorted(pasta.glob("*.md")):
        conteudo = arquivo.read_text(encoding="utf-8")
        titulo_doc = conteudo.splitlines()[0].lstrip("# ").strip()
        for bloco in re.split(r"\n(?=## )", conteudo):
            linhas = bloco.strip().splitlines()
            if not linhas or linhas[0].startswith("# "):
                continue
            secao = linhas[0].lstrip("# ").strip()
            texto = " ".join(linha.strip() for linha in linhas[1:] if linha.strip())
            trechos.append({"documentoId": arquivo.stem, "titulo": titulo_doc, "secao": secao, "texto": texto})
    return trechos


class IndiceBm25:
    def __init__(self, trechos: list[dict], k1: float = 1.5, b: float = 0.75):
        self.trechos = trechos
        self.k1, self.b = k1, b
        self.termos = [Counter(normalizar(t["titulo"] + " " + t["secao"] + " " + t["texto"])) for t in trechos]
        self.tamanhos = [sum(c.values()) for c in self.termos]
        self.media = sum(self.tamanhos) / max(len(self.tamanhos), 1)
        frequencia_docs = Counter(termo for c in self.termos for termo in c)
        n = len(trechos)
        self.idf = {t: math.log(1 + (n - df + 0.5) / (df + 0.5)) for t, df in frequencia_docs.items()}

    def buscar(self, consulta: str, k: int = 4) -> list[dict]:
        termos_consulta = normalizar(consulta)
        pontuados = []
        for i, contagem in enumerate(self.termos):
            nota = 0.0
            for termo in termos_consulta:
                f = contagem.get(termo, 0)
                if f:
                    nota += self.idf[termo] * f * (self.k1 + 1) / (
                        f + self.k1 * (1 - self.b + self.b * self.tamanhos[i] / self.media))
            if nota > 0:
                pontuados.append((nota, i))
        pontuados.sort(key=lambda par: (-par[0], par[1]))
        return [{**self.trechos[i], "score": round(nota, 4)} for nota, i in pontuados[:k]]


_indice = None


def indice() -> IndiceBm25:
    global _indice
    if _indice is None:
        _indice = IndiceBm25(carregar_trechos())
    return _indice
