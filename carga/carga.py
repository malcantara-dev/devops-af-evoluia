"""Teste de carga do RNF01: 95% das classificacoes em ate 2 s com 300 usuarios simultaneos.

Cada usuario virtual faz login no gateway e envia avaliacoes de competencia em sequencia durante
o tempo do teste. No fim mostra p50, p95, p99 e o percentual de respostas abaixo de 2 s.

Uso no compose (nao sobe junto com a aplicacao, so quando chamado):
    docker compose --profile carga run --rm carga
Variaveis: GATEWAY_URL, USUARIOS (300), DURACAO_SEGUNDOS (30), LIMITE_MS (2000).
"""
import json
import os
import random
import statistics
import threading
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor

GATEWAY = os.getenv("GATEWAY_URL", "http://localhost:8080")
USUARIOS = int(os.getenv("USUARIOS", "300"))
DURACAO = float(os.getenv("DURACAO_SEGUNDOS", "30"))
LIMITE_MS = float(os.getenv("LIMITE_MS", "2000"))
CONTAS = [("ana", "ana123", 1), ("bruno", "bruno123", 2), ("carla", "carla123", 3), ("diego", "diego123", 4)]


def requisicao(metodo, caminho, corpo=None, token=None, timeout=10):
    req = urllib.request.Request(GATEWAY + caminho, method=metodo,
                                 data=json.dumps(corpo).encode() if corpo is not None else None)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    with urllib.request.urlopen(req, timeout=timeout) as resposta:
        return resposta.status, json.loads(resposta.read() or b"null")


def entrar():
    tokens = {}
    for login, senha, colaborador in CONTAS:
        _, dados = requisicao("POST", "/api/auth/login", {"login": login, "senha": senha})
        tokens[colaborador] = dados["token"]
    return tokens


def avaliacao_aleatoria(colaborador):
    return {"colaboradorId": colaborador, "mesesExperiencia": random.randint(0, 150),
            "cursosConcluidos": random.randint(0, 25), "mediaAvaliacoes": round(random.uniform(3, 10), 1),
            "horasEstudoSemana": random.randint(0, 20), "notaTesteTecnico": random.randint(0, 100),
            "conheceRest": random.random() > 0.5, "conheceBancoDados": random.random() > 0.5}


def usuario_virtual(tokens, fim, tempos, erros, trava):
    colaborador = random.choice(list(tokens))
    while time.monotonic() < fim:
        inicio = time.perf_counter()
        try:
            requisicao("POST", "/api/competencias/avaliacoes", avaliacao_aleatoria(colaborador), tokens[colaborador])
            with trava:
                tempos.append((time.perf_counter() - inicio) * 1000)
        except (urllib.error.URLError, TimeoutError, OSError) as erro:
            with trava:
                erros.append(str(erro)[:80])


def percentil(valores, p):
    ordenados = sorted(valores)
    return ordenados[min(len(ordenados) - 1, int(round(p / 100 * (len(ordenados) - 1))))]


def main():
    print(f"Teste de carga RNF01 -> {GATEWAY} | {USUARIOS} usuarios simultaneos | {DURACAO:.0f} s")
    tokens = entrar()
    tempos, erros, trava = [], [], threading.Lock()
    fim = time.monotonic() + DURACAO
    with ThreadPoolExecutor(max_workers=USUARIOS) as pool:
        for _ in range(USUARIOS):
            pool.submit(usuario_virtual, tokens, fim, tempos, erros, trava)
    if not tempos:
        print("Nenhuma requisicao concluida. Erros:", erros[:5])
        raise SystemExit(1)
    dentro = sum(1 for t in tempos if t <= LIMITE_MS) / len(tempos) * 100
    p95 = percentil(tempos, 95)
    print(f"Requisicoes: {len(tempos)} ok, {len(erros)} erro(s) | vazao {len(tempos) / DURACAO:.1f} req/s")
    print(f"Latencia ms -> media {statistics.mean(tempos):.0f} | p50 {percentil(tempos, 50):.0f} "
          f"| p95 {p95:.0f} | p99 {percentil(tempos, 99):.0f} | max {max(tempos):.0f}")
    print(f"Respostas em ate {LIMITE_MS:.0f} ms: {dentro:.1f}%")
    aprovado = dentro >= 95 and len(erros) <= len(tempos) * 0.05
    print("RNF01:", "ATENDIDO" if aprovado else "NAO ATENDIDO neste ambiente")
    raise SystemExit(0 if aprovado else 2)


if __name__ == "__main__":
    main()
