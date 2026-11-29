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
    canal = CanalFalso()
    corpo = json.dumps({"jobId": "job-1", "semente": 7}).encode()
    worker.PAUSA_POR_ETAPA = 0

    worker.ao_receber(canal, SimpleNamespace(delivery_tag=1), None, corpo)

    assert canal.acks == [1]
    assert json.loads(treinamento.caminho_metadados().read_text())["jobId"] == "job-1"


def test_mensagem_invalida_vai_para_a_dlq_sem_reenfileirar():
    canal = CanalFalso()

    worker.ao_receber(canal, SimpleNamespace(delivery_tag=9), None, b"isto nao e json")

    assert canal.acks == []
    assert canal.nacks == [(9, False)]


def test_filas_tem_os_mesmos_argumentos_do_competencia_service():
    assert worker.ARGUMENTOS_FILA == {"x-dead-letter-exchange": "",
                                      "x-dead-letter-routing-key": "ml.treinamento.solicitacoes.dlq"}
