from fastapi.testclient import TestClient

from app import documentos
from app.main import app

cliente = TestClient(app)


def test_quebra_os_documentos_institucionais_em_trechos_por_secao():
    trechos = documentos.carregar_trechos()
    ids = {t["documentoId"] for t in trechos}
    assert {"trilha-iniciante", "trilha-intermediaria", "trilha-avancada", "politica-uso-ia-e-lgpd"} <= ids
    assert all(t["texto"] and t["secao"] for t in trechos)


def test_busca_traz_a_trilha_do_nivel_pedido_no_topo():
    resposta = cliente.post("/documentos/buscar", json={"consulta": "cursos para nivel iniciante fundamentos", "k": 3})
    trechos = resposta.json()["trechos"]
    assert resposta.status_code == 200
    assert trechos[0]["documentoId"] == "trilha-iniciante"
    assert trechos == sorted(trechos, key=lambda t: -t["score"])


def test_busca_sobre_mensageria_encontra_o_curso_de_rabbitmq():
    trechos = cliente.post("/documentos/buscar", json={"consulta": "quero aprender filas e RabbitMQ"}).json()["trechos"]
    assert any("Mensageria com RabbitMQ" in t["texto"] for t in trechos)


def test_consulta_sem_relacao_nao_inventa_trechos():
    assert cliente.post("/documentos/buscar", json={"consulta": "receita de bolo"}).json()["trechos"] == []


def test_lista_os_documentos_indexados():
    assert len(cliente.get("/documentos").json()) == 7
