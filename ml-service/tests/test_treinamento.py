from pathlib import Path
import tempfile

from app import dados, treinamento


def test_dataset_e_reproduzivel_e_tem_os_tres_niveis():
    x1, y1 = dados.gerar(semente=7)
    x2, y2 = dados.gerar(semente=7)
    assert (x1 == x2).all() and (y1 == y2).all()
    assert set(y1) == {"INICIANTE", "INTERMEDIARIO", "AVANCADO"}


def test_treino_publica_modelo_e_metricas_com_divisao_70_15_15():
    pasta = Path(tempfile.mkdtemp())
    etapas = []

    metadados = treinamento.treinar(job_id="teste", pasta=pasta, progresso=lambda p, e: etapas.append(p))

    assert treinamento.caminho_modelo(pasta).exists()
    assert treinamento.caminho_metadados(pasta).exists()
    assert metadados["jobId"] == "teste"
    assert metadados["acuracia"] >= 0.80
    total = sum(metadados["amostras"].values())
    assert abs(metadados["amostras"]["treino"] / total - 0.70) < 0.01
    assert etapas == [10, 30, 60, 85, 100]
