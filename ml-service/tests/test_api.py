from fastapi.testclient import TestClient

from app.main import app

INICIANTE = {"mesesExperiencia": 2, "cursosConcluidos": 0, "mediaAvaliacoes": 4.5, "horasEstudoSemana": 1,
             "notaTesteTecnico": 15, "conheceRest": False, "conheceBancoDados": False}
AVANCADO = {"mesesExperiencia": 96, "cursosConcluidos": 24, "mediaAvaliacoes": 9.4, "horasEstudoSemana": 15,
            "notaTesteTecnico": 92, "conheceRest": True, "conheceBancoDados": True}


def test_health_informa_a_versao_do_modelo():
    with TestClient(app) as cliente:
        corpo = cliente.get("/health").json()
    assert corpo["status"] == "UP"
    assert corpo["versaoModelo"].startswith("v")


def test_classifica_perfis_extremos():
    with TestClient(app) as cliente:
        iniciante = cliente.post("/predict", json=INICIANTE).json()
        avancado = cliente.post("/predict", json=AVANCADO).json()
    assert iniciante["nivel"] == "INICIANTE"
    assert avancado["nivel"] == "AVANCADO"
    assert abs(sum(avancado["probabilidades"].values()) - 1) < 0.01


def test_rejeita_avaliacao_fora_da_faixa():
    with TestClient(app) as cliente:
        resposta = cliente.post("/predict", json={**INICIANTE, "mediaAvaliacoes": 11})
    assert resposta.status_code == 422


def test_expoe_metricas_do_modelo():
    with TestClient(app) as cliente:
        corpo = cliente.get("/modelo").json()
    assert corpo["dadosSinteticos"] is True
    assert set(corpo["classes"]) == {"INICIANTE", "INTERMEDIARIO", "AVANCADO"}
