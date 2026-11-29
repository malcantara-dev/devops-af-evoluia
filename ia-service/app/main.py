"""ia-service: fronteira de IA da plataforma (Desafio 3).

Servico Python independente do Core: tem deploy, escala e ciclo de atualizacao proprios.
Se ele cair, o Core continua funcionando com a recomendacao de fallback.
"""
from fastapi import FastAPI
from pydantic import BaseModel, Field

from . import assistente, documentos, recomendacao

app = FastAPI(title="ia-service", version="2.0.0",
              description="Recomendacao (AC2), assistente (AC2) e recuperacao de documentos institucionais para o RAG (AF)")


class PedidoRecomendacao(BaseModel):
    usuarioId: int
    concluidos: list[str] = Field(default_factory=list)
    catalogo: list[str] = Field(default_factory=list)
    limite: int = 3


class Pergunta(BaseModel):
    pergunta: str


class ConsultaDocumentos(BaseModel):
    consulta: str = Field(min_length=2, max_length=500)
    k: int = Field(default=4, ge=1, le=10)


@app.get("/health")
def health():
    return {"status": "UP"}


@app.post("/recomendacoes")
def recomendar(pedido: PedidoRecomendacao):
    return {
        "usuarioId": pedido.usuarioId,
        "modelo": "conteudo-jaccard-v1",
        "recomendacoes": recomendacao.recomendar(pedido.concluidos, pedido.catalogo, pedido.limite),
    }


@app.post("/assistente/perguntar")
def perguntar(pergunta: Pergunta):
    return assistente.perguntar(pergunta.pergunta)


@app.get("/documentos")
def listar_documentos():
    vistos = {}
    for trecho in documentos.indice().trechos:
        vistos.setdefault(trecho["documentoId"], {"documentoId": trecho["documentoId"], "titulo": trecho["titulo"],
                                                  "secoes": 0})["secoes"] += 1
    return list(vistos.values())


@app.post("/documentos/buscar")
def buscar_documentos(consulta: ConsultaDocumentos):
    """AF - RF03: devolve os trechos mais relevantes para fundamentar a recomendacao (retrieval do RAG)."""
    return {"consulta": consulta.consulta, "algoritmo": "BM25",
            "trechos": documentos.indice().buscar(consulta.consulta, consulta.k)}
