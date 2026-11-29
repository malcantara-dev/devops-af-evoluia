"""Dataset de avaliacoes de competencia usado no treino (RF02).

Os dados sao SINTETICOS e reproduziveis: a semente fixa gera sempre o mesmo CSV. Eles existem para
a equipe estudar o fluxo de ML de ponta a ponta, nao para tirar conclusoes sobre pessoas reais.
"""
import csv
from pathlib import Path

import numpy as np

FEATURES = [
    "mesesExperiencia",
    "cursosConcluidos",
    "mediaAvaliacoes",
    "horasEstudoSemana",
    "notaTesteTecnico",
    "conheceRest",
    "conheceBancoDados",
]
NIVEIS = ["INICIANTE", "INTERMEDIARIO", "AVANCADO"]

CSV_PADRAO = Path(__file__).resolve().parent.parent / "dados" / "avaliacoes_competencia.csv"


def pontuacao(meses, cursos, media, horas, teste, rest, banco):
    """Regra de negocio que rotula o nivel: pesa experiencia, formacao e desempenho tecnico."""
    return (np.minimum(meses, 120) * 0.18 + np.minimum(cursos, 30) * 0.9 + media * 2.2
            + np.minimum(horas, 25) * 0.35 + teste * 0.22 + rest * 4 + banco * 4)


def gerar(amostras: int = 1500, semente: int = 42) -> tuple[np.ndarray, np.ndarray]:
    rng = np.random.default_rng(semente)
    meses = rng.integers(0, 181, amostras)
    cursos = rng.integers(0, 31, amostras)
    media = np.round(rng.uniform(3, 10, amostras), 1)
    horas = rng.integers(0, 26, amostras)
    teste = rng.integers(0, 101, amostras)
    rest = rng.integers(0, 2, amostras)
    banco = rng.integers(0, 2, amostras)

    score = pontuacao(meses, cursos, media, horas, teste, rest, banco) + rng.normal(0, 2.5, amostras)
    rotulos = np.where(score < 55, "INICIANTE", np.where(score < 70, "INTERMEDIARIO", "AVANCADO"))
    x = np.column_stack([meses, cursos, media, horas, teste, rest, banco]).astype(float)
    return x, rotulos


def salvar_csv(caminho: Path = CSV_PADRAO, amostras: int = 1500, semente: int = 42) -> Path:
    x, y = gerar(amostras, semente)
    caminho.parent.mkdir(parents=True, exist_ok=True)
    with caminho.open("w", newline="", encoding="utf-8") as arquivo:
        escritor = csv.writer(arquivo, lineterminator="\n")
        escritor.writerow(FEATURES + ["nivel"])
        for linha, rotulo in zip(x, y):
            escritor.writerow([int(v) if i != 2 else v for i, v in enumerate(linha)] + [rotulo])
    return caminho


def carregar_csv(caminho: Path = CSV_PADRAO) -> tuple[np.ndarray, np.ndarray]:
    if not caminho.exists():
        salvar_csv(caminho)
    with caminho.open(encoding="utf-8") as arquivo:
        linhas = list(csv.DictReader(arquivo))
    x = np.array([[float(linha[f]) for f in FEATURES] for linha in linhas])
    y = np.array([linha["nivel"] for linha in linhas])
    return x, y


if __name__ == "__main__":
    print("Dataset gerado em", salvar_csv())
