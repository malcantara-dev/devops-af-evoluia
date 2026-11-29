import json
from types import SimpleNamespace

from app import treinamento, worker


class CanalFalso:
    def __init__(self):
        self.acks, self.nacks = [], []

    def basic_ack(self, delivery_tag):
        self.acks.append(delivery_tag)

    def basic_nack(self, delivery_tag, requeue):
        self.nacks.append((delivery_tag, requeue))


def test_treina_e_confirma_a_mensagem_so_depois_de_publicar_o_modelo():
    canal, eventos = CanalFalso(), []
    corpo = json.dumps({"jobId": "job-1", "semente": 7}).encode()
    worker.PAUSA_POR_ETAPA = 0

    worker.ao_receber(canal, SimpleNamespace(delivery_tag=1), None, corpo, publicar_evento=eventos.append)

    assert canal.acks == [1]
    assert json.loads(treinamento.caminho_metadados().read_text())["jobId"] == "job-1"


def test_publica_o_andamento_do_inicio_ao_fim():
    eventos = []
    corpo = json.dumps({"jobId": "job-2"}).encode()

    worker.processar(corpo, eventos.append, pausa=0)

    status = [e["status"] for e in eventos]
    progressos = [e["progresso"] for e in eventos]
    assert status[0] == "EM_TREINAMENTO" and status[-1] == "CONCLUIDA"
    assert progressos == sorted(progressos) and progressos[-1] == 100
    assert eventos[-1]["versaoModelo"].startswith("v") and 0 < eventos[-1]["acuracia"] <= 1
    assert all(e["jobId"] == "job-2" for e in eventos)


def test_falha_no_treino_publica_falhou_e_manda_para_a_dlq(monkeypatch):
    canal, eventos = CanalFalso(), []

    def treino_quebrado(**_kwargs):
        raise RuntimeError("dataset corrompido")

    monkeypatch.setattr(treinamento, "treinar", treino_quebrado)
    worker.ao_receber(canal, SimpleNamespace(delivery_tag=5), None, json.dumps({"jobId": "job-3"}).encode(),
                      publicar_evento=eventos.append)

    assert canal.nacks == [(5, False)]
    assert eventos[-1]["status"] == "FALHOU" and "dataset corrompido" in eventos[-1]["mensagem"]


def test_mensagem_invalida_vai_para_a_dlq_sem_reenfileirar():
    canal = CanalFalso()

    worker.ao_receber(canal, SimpleNamespace(delivery_tag=9), None, b"isto nao e json", publicar_evento=lambda e: None)

    assert canal.acks == []
    assert canal.nacks == [(9, False)]


def test_filas_tem_os_mesmos_argumentos_do_competencia_service():
    assert worker.ARGUMENTOS_FILA == {"x-dead-letter-exchange": "",
                                      "x-dead-letter-routing-key": "ml.treinamento.solicitacoes.dlq"}
