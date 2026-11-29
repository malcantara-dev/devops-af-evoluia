"""Modelo em memoria para a inferencia (RF02).

A previsao nao le disco a cada chamada: o modelo fica carregado e so e recarregado quando o worker
publica uma versao nova (o arquivo de metadados muda). Isso mantem a classificacao abaixo de
milissegundos e ajuda a cumprir o RNF01 (95% das consultas em ate 2 s).
"""
import json
import threading
from pathlib import Path

import joblib
import numpy as np

from . import treinamento


class ModeloCompetencia:
    def __init__(self, pasta: Path = None):
        self._pasta = pasta
        self._trava = threading.Lock()
        self._modelo = None
        self._metadados = None
        self._carimbo = None

    @property
    def pasta(self) -> Path:
        return self._pasta or treinamento.PASTA_MODELOS

    def garantir_modelo(self) -> None:
        """Na primeira subida nao existe modelo: treina a versao base de forma sincrona (leva < 1 s)."""
        if not treinamento.caminho_metadados(self.pasta).exists():
            treinamento.treinar(job_id="base", pasta=self.pasta)
        self._recarregar_se_mudou()

    def _recarregar_se_mudou(self) -> None:
        arquivo = treinamento.caminho_metadados(self.pasta)
        carimbo = arquivo.stat().st_mtime_ns if arquivo.exists() else None
        if carimbo == self._carimbo and self._modelo is not None:
            return
        with self._trava:
            if carimbo == self._carimbo and self._modelo is not None:
                return
            self._modelo = joblib.load(treinamento.caminho_modelo(self.pasta))
            self._metadados = json.loads(arquivo.read_text(encoding="utf-8"))
            self._carimbo = carimbo

    def metadados(self) -> dict:
        self._recarregar_se_mudou()
        return self._metadados

    def classificar(self, valores: list[float]) -> dict:
        self._recarregar_se_mudou()
        linha = np.array([valores], dtype=float)
        probabilidades = self._modelo.predict_proba(linha)[0]
        classes = [str(c) for c in self._modelo.classes_]
        melhor = int(np.argmax(probabilidades))
        return {
            "nivel": classes[melhor],
            "confianca": round(float(probabilidades[melhor]), 4),
            "probabilidades": {c: round(float(p), 4) for c, p in zip(classes, probabilidades)},
            "versaoModelo": self._metadados["versao"],
        }
