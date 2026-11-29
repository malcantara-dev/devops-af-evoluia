"""ml-service: classificacao do nivel de competencia do colaborador (RF02).

Servico FastAPI independente. Recebe as respostas da avaliacao de competencias e devolve o nivel
(INICIANTE, INTERMEDIARIO ou AVANCADO) com as probabilidades e a versao do modelo que respondeu.
Quem chama e o competencia-service (Spring Boot), por REST sincrono.
"""
from contextlib import asynccontextmanager

from fastapi import FastAPI
from pydantic import BaseModel, Field

from .modelo import ModeloCompetencia

modelo = ModeloCompetencia()


@asynccontextmanager
async def ciclo_de_vida(_app: FastAPI):
    modelo.garantir_modelo()
    yield


app = FastAPI(title="ml-service", version="1.0.0", lifespan=ciclo_de_vida,
              description="Classificacao do nivel de competencia por regressao logistica (RF02)")


class AvaliacaoCompetencia(BaseModel):
    mesesExperiencia: int = Field(ge=0, le=600)
    cursosConcluidos: int = Field(ge=0, le=200)
    mediaAvaliacoes: float = Field(ge=0, le=10)
    horasEstudoSemana: int = Field(ge=0, le=80)
    notaTesteTecnico: int = Field(ge=0, le=100)
    conheceRest: bool
    conheceBancoDados: bool

    def como_vetor(self) -> list[float]:
        return [self.mesesExperiencia, self.cursosConcluidos, self.mediaAvaliacoes, self.horasEstudoSemana,
                self.notaTesteTecnico, int(self.conheceRest), int(self.conheceBancoDados)]


@app.get("/health")
def health():
    return {"status": "UP", "versaoModelo": modelo.metadados()["versao"]}


@app.post("/predict")
def predict(avaliacao: AvaliacaoCompetencia):
    return modelo.classificar(avaliacao.como_vetor())


@app.get("/modelo")
def modelo_atual():
    return modelo.metadados()
