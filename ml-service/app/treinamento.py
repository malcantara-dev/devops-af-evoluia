"""Treinamento do classificador de nivel de competencia (RF02).

Regressao logistica multiclasse com padronizacao. Divisao estratificada 70/15/15 (treino, validacao
e teste). O modelo e os metadados sao gravados de forma atomica no volume compartilhado, entao a API
nunca le um arquivo pela metade enquanto o worker esta treinando.
"""
import json
import os
import time
from datetime import datetime, timezone
from pathlib import Path
from typing import Callable, Optional

import joblib
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score, confusion_matrix, f1_score
from sklearn.model_selection import train_test_split
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler

from . import dados

PASTA_MODELOS = Path(os.getenv("MODEL_DIR", "/models"))
ARQUIVO_MODELO = "modelo.joblib"
ARQUIVO_METADADOS = "metadados.json"

Progresso = Callable[[int, str], None]


def caminho_modelo(pasta: Path = None) -> Path:
    return (pasta or PASTA_MODELOS) / ARQUIVO_MODELO


def caminho_metadados(pasta: Path = None) -> Path:
    return (pasta or PASTA_MODELOS) / ARQUIVO_METADADOS


def _gravar_atomico(destino: Path, escrever) -> None:
    temporario = destino.with_suffix(destino.suffix + ".tmp")
    escrever(temporario)
    os.replace(temporario, destino)


def treinar(job_id: str = "inicial", semente: int = 42, pasta: Path = None,
            progresso: Optional[Progresso] = None, pausa_segundos: float = 0.0) -> dict:
    """Treina, avalia e publica uma nova versao do modelo. Devolve os metadados gravados."""
    pasta = pasta or PASTA_MODELOS
    pasta.mkdir(parents=True, exist_ok=True)
    avisar = progresso or (lambda _pct, _etapa: None)

    avisar(10, "Carregando o dataset de avaliacoes")
    x, y = dados.carregar_csv()
    time.sleep(pausa_segundos)

    avisar(30, "Separando treino, validacao e teste (70/15/15)")
    x_treino, x_resto, y_treino, y_resto = train_test_split(
        x, y, test_size=0.30, stratify=y, random_state=semente)
    x_validacao, x_teste, y_validacao, y_teste = train_test_split(
        x_resto, y_resto, test_size=0.50, stratify=y_resto, random_state=semente)
    time.sleep(pausa_segundos)

    avisar(60, "Treinando a regressao logistica")
    modelo = make_pipeline(StandardScaler(), LogisticRegression(max_iter=1000, random_state=semente))
    modelo.fit(x_treino, y_treino)
    time.sleep(pausa_segundos)

    avisar(85, "Avaliando o modelo no conjunto de teste")
    previsto_validacao = modelo.predict(x_validacao)
    previsto_teste = modelo.predict(x_teste)
    agora = datetime.now(timezone.utc)
    metadados = {
        "versao": agora.strftime("v%Y%m%d%H%M%S"),
        "jobId": job_id,
        "semente": semente,
        "treinadoEm": agora.isoformat(),
        "algoritmo": "LogisticRegression + StandardScaler",
        "amostras": {"treino": len(y_treino), "validacao": len(y_validacao), "teste": len(y_teste)},
        "acuraciaValidacao": round(float(accuracy_score(y_validacao, previsto_validacao)), 4),
        "acuracia": round(float(accuracy_score(y_teste, previsto_teste)), 4),
        "f1Macro": round(float(f1_score(y_teste, previsto_teste, average="macro")), 4),
        "classes": [str(c) for c in modelo.classes_],
        "matrizConfusao": confusion_matrix(y_teste, previsto_teste, labels=modelo.classes_).tolist(),
        "features": dados.FEATURES,
        "dadosSinteticos": True,
    }
    time.sleep(pausa_segundos)

    _gravar_atomico(caminho_modelo(pasta), lambda destino: joblib.dump(modelo, destino))
    _gravar_atomico(caminho_metadados(pasta),
                    lambda destino: destino.write_text(json.dumps(metadados, indent=2), encoding="utf-8"))
    avisar(100, "Modelo publicado")
    return metadados
