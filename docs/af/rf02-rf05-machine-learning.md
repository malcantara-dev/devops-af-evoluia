# RF02 e RF05 - Machine Learning de competências (Henrique Bicudo Paulino)

Este documento detalha os dois requisitos de Machine Learning da AF e as evidências do RNF01.

| Requisito | O que entrega | Onde está |
|---|---|---|
| **RF02** - Classificar o nível de competência do colaborador utilizando ML | Avaliação de competências → nível INICIANTE, INTERMEDIARIO ou AVANCADO, com probabilidades e versão do modelo | `ml-service` (FastAPI + scikit-learn) e `competencia-service` (Spring Boot, hexagonal) |
| **RF05** - Permitir que o usuário acompanhe o andamento das solicitações de treinamento de modelos | Linha do tempo do treino (fila → treinando x% → concluído/falhou) atualizada por eventos | `ml-worker` publica eventos; `competencia-service` consome e expõe `/api/treinamentos` |
| RNF01 (apoio) - 95% das classificações em até 2 s com 300 usuários | Teste de carga automatizado e métrica `competencia.classificacao` com p95 no Prometheus | `carga/carga.py` |

## 1. O modelo (RF02)

- **Dataset**: `ml-service/dados/avaliacoes_competencia.csv`, 1.500 avaliações **sintéticas** e reproduzíveis
  (semente 42), geradas por `app/dados.py`. Classes equilibradas: 502 iniciantes, 578 intermediários, 420 avançados.
- **Features** (o que o colaborador responde na avaliação): meses de experiência, cursos concluídos, média nas
  avaliações, horas de estudo por semana, nota no teste técnico, conhece REST, conhece banco de dados.
- **Algoritmo**: `StandardScaler` + `LogisticRegression` multiclasse (`app/treinamento.py`).
- **Divisão**: 70% treino, 15% validação, 15% teste, estratificada.
- **Métricas da versão base**: acurácia de teste ≈ 0,84 e F1 macro ≈ 0,84, mais a matriz de confusão
  (`GET /api/competencias/modelo`).
- **Publicação atômica**: o modelo e os metadados são gravados em arquivo temporário e trocados com
  `os.replace`, então a API nunca lê um modelo pela metade enquanto o worker treina.
- **Recarga sem reinício**: a API mantém o modelo em memória e só recarrega quando o arquivo de metadados muda
  (volume `ml_models` compartilhado com o worker).

## 2. Fluxo síncrono da classificação (RF02)

A classificação precisa de resposta imediata (o colaborador está olhando a tela), então é **REST síncrono com
timeout de 1,5 s**. Se o ML cair, o usuário recebe **503 na hora**, em vez de ficar preso.

```mermaid
sequenceDiagram
    actor C as Colaborador
    participant F as Front-end (Nginx)
    participant G as Gateway
    participant CS as competencia-service
    participant ML as ml-service (FastAPI)
    participant DB as PostgreSQL (schema competencia)
    C->>F: Preenche a avaliação
    F->>G: POST /api/competencias/avaliacoes (JWT)
    G->>CS: repassa com X-Usuario-* (identidade validada)
    CS->>CS: domínio valida as faixas; colaborador só avalia a si mesmo
    CS->>ML: POST /predict (timeout 1,5 s)
    ML-->>CS: nível, confiança, probabilidades, versaoModelo
    CS->>DB: grava no histórico
    CS-->>G: 201 + resultado
    G-->>F: 201
```

### Arquitetura hexagonal do competencia-service

| Camada | Pacote | Exemplos |
|---|---|---|
| Domínio | `domain` | `AvaliacaoCompetencia` (valida faixas), `Classificacao`, `NivelCompetencia` |
| Portas de entrada | `application.port.in` | `ClassificarCompetenciaUseCase` |
| Portas de saída | `application.port.out` | `ClassificadorDeCompetenciaPort`, `AvaliacaoRepositorioPort` |
| Casos de uso | `application.service` | `ClassificacaoService` (Java puro, sem Spring) |
| Adapters | `adapter.in.web`, `adapter.out.ml`, `adapter.out.persistence` | `CompetenciaController`, `FastApiClassificadorAdapter`, `AvaliacaoJpaAdapter` |

As regras são verificadas pelo `ArquiteturaHexagonalTest` (ArchUnit): o domínio não depende de Spring nem de
adapters, e o caso de uso só conhece as portas.

## 3. Acompanhamento do treinamento (RF05)

O pedido de treino é assíncrono (RNF02, do Matheus). O RF05 fecha o ciclo: o `ml-worker` publica um **evento
de andamento** a cada etapa em `ml.treinamento.eventos`, e o `competencia-service` consome esses eventos e
atualiza a solicitação. Ninguém precisa ficar perguntando ao ML "já terminou?".

| Status | Quem define | Significado |
|---|---|---|
| `RECEBIDA` | competencia-service | Gravada no outbox, ainda não confirmada pelo RabbitMQ |
| `NA_FILA` | competencia-service | RabbitMQ confirmou; espera o worker |
| `EM_TREINAMENTO` | ml-worker (evento) | 5% → 10% → 30% → 60% → 85%, com a etapa atual |
| `CONCLUIDA` | ml-worker (evento) | Nova versão publicada, com acurácia e F1 macro |
| `FALHOU` | ml-worker (evento) | Mensagem com o erro; o pedido vai para a DLQ |

Regras do domínio (`SolicitacaoTreinamento.aplicar`), pensadas para entrega *at-least-once*:

- estado final (`CONCLUIDA`/`FALHOU`) não muda mais;
- o progresso nunca anda para trás com evento atrasado;
- se o worker for mais rápido que a gravação do `NA_FILA`, o status não volta (atualização atômica no banco).

```mermaid
sequenceDiagram
    participant W as ml-worker
    participant Q as RabbitMQ
    participant CS as competencia-service
    participant F as Tela "Treinamentos do modelo"
    W->>Q: evento EM_TREINAMENTO 10% "Carregando o dataset"
    Q->>CS: @RabbitListener ml.treinamento.eventos
    CS->>CS: aplica no domínio e grava a linha do tempo
    F->>CS: GET /api/treinamentos/{id} (a cada 2 s, via gateway)
    W->>Q: evento CONCLUIDA 100% versão, acurácia, F1
    Q->>CS: atualiza status e métricas
```

## 4. RNF01 - desempenho da classificação

- Inferência com o modelo em memória (milissegundos) e `uvicorn --workers 2` no `ml-service`.
- Timeout total de 1,5 s, abaixo dos 2 s do requisito, inclusive para abrir a conexão (achado do teste de carga:
  com 500 ms só para conectar, o pico de 300 usuários gerava 503).
- Métrica `competencia_classificacao_seconds` com percentis 50/95/99 no `/actuator/prometheus`.
- Teste de carga: `docker compose --profile carga run --rm carga`.

Resultado medido no notebook da equipe (todos os serviços na mesma máquina, sem Docker):

| Usuários simultâneos | Requisições | Erros | Vazão | p50 | p95 | p99 | ≤ 2 s |
|---|---|---|---|---|---|---|---|
| 300 | 14.133 | 0 | 706 req/s | 404 ms | 546 ms | 1.284 ms | 100% |

## 5. Como testar

```bash
cd ml-service && pip install -r requirements-dev.txt && pytest          # 11 testes
cd competencia-service && mvn test                                        # 26 testes
```

Na interface: entre como `ana` → aba **Avaliação de competências**; entre como `gestor` → aba
**Treinamentos do modelo** → "Solicitar treinamento" e acompanhe a barra de progresso.
