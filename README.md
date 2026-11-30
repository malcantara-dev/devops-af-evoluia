# EvoluIA - Plataforma Inteligente de Educação Corporativa

Avaliação Final (AF) de **DevOps e QA** - Grupo 7. A EvoluIA permite que colaboradores façam avaliações de
competências, recebam recomendações personalizadas de cursos baseadas nos documentos da empresa e sejam
acompanhados por agentes de IA, sempre com a autorização deles. É a evolução direta do MVP de gamificação
construído na [AC1](https://github.com/malcantara-dev/devops-ac1-atdd) e na
[AC2](https://github.com/malcantara-dev/devops-ac2-architecture-lab) (a tag `ac2-final` marca o ponto de partida).

## Equipe

| Integrante | RA | Papel | Requisitos da AF |
|---|---|---|---|
| Matheus de Alcantara Teixeira | 235405 | Tech Lead (aprova os PRs) | RNF02 - treinamento resiliente · RNF03 - segurança e controle de acesso dos agentes |
| Henrique Bicudo Paulino | 235198 | Desenvolvedor | RF02 - classificação de competência com ML · RF05 - acompanhamento dos treinamentos |
| Rafael Silva Fiamengue | 224867 | Desenvolvedor | RF03 - recomendação com RAG · RF04 - agentes de IA com autorização do usuário |

Todos os commits entraram por branch → pull request → aprovação do tech lead → merge na `main`.

## Como executar

Pré-requisito: Docker Desktop. **Um único comando**, na raiz do repositório:

```bash
docker compose up --build
```

A primeira subida compila os 4 serviços Java e as imagens Python dentro do próprio Docker (alguns minutos).
Opcional: para o RAG e o agente usarem um LLM de verdade, copie `.env.example` para `.env` e preencha
`LLM_API_KEY` (padrão: Google Gemini, pelo endpoint compatível com a OpenAI). Sem chave tudo funciona em modo
**FALLBACK**, sinalizado na tela. O `.env` está no `.gitignore` e nunca vai para o repositório.

| Endereço | O que é |
|---|---|
| http://localhost:3000 | **Front-end da EvoluIA** |
| http://localhost:8080 | Spring Cloud Gateway (API) |
| http://localhost:15672 | RabbitMQ Management (guest / guest) |
| http://localhost:3001 | Grafana (admin / admin) · http://localhost:9090 Prometheus |
| http://localhost:5050 | pgAdmin |

Usuários de **demonstração** (as senhas ficam no gateway só como hash BCrypt):

| Login | Senha | Papel | Colaborador |
|---|---|---|---|
| `ana` | `ana123` | COLABORADOR | #1 Ana Souza |
| `bruno` | `bruno123` | COLABORADOR | #2 Bruno Lima |
| `carla` / `diego` | `carla123` / `diego123` | COLABORADOR | #3 / #4 |
| `gestor` | `gestor123` | GESTOR | - |

---

## 1. O problema

Estudo de caso da AF: uma empresa de educação corporativa quer uma plataforma inteligente para avaliar
competências, recomendar cursos com base em documentos institucionais (RAG) e usar agentes de IA para orientar e
acompanhar a aprendizagem. A equipe é **pequena** e quer **evitar complexidade operacional desnecessária**, mas
prevê **crescimento de usuários** e precisa **evoluir os componentes de IA de forma independente**.

| ID | Requisito | Situação na AF |
|---|---|---|
| RF01 | Cadastro e consulta de colaboradores e cursos | Já existia (Core da AC1/AC2), agora atrás do gateway e com papéis |
| **RF02** | Classificar o nível de competência do colaborador utilizando ML | **Implementado** - Henrique |
| **RF03** | Recomendar cursos com informações recuperadas de documentos institucionais por RAG | **Implementado** - Rafael |
| **RF04** | Agentes de IA coordenam orientação e acompanhamento, com autorização do usuário | **Implementado** - Rafael |
| **RF05** | Acompanhar o andamento das solicitações de treinamento de modelos | **Implementado** - Henrique |
| RNF01 | 95% das classificações em até 2 s com 300 usuários simultâneos | Atendido no teste de carga (p95 546 ms) |
| **RNF02** | Continuar aceitando treinamentos com o serviço de ML indisponível | **Implementado** - Matheus |
| **RNF03** | Proteger dados pessoais e controlar o acesso dos agentes a informações e ferramentas | **Implementado** - Matheus |
| RNF04 | Evolução independente dos componentes de IA sem afetar cadastro e consulta | Atendido pela arquitetura (serviços de IA separados) |
| RNF05 | Custos compatíveis com equipe reduzida | Atendido pela arquitetura (híbrida, 1 compose, 1 Postgres) |

Os seis requisitos destacados são **inéditos**: não existiam na AC1 nem na AC2. Detalhamento por integrante:
[RF02 e RF05](docs/af/rf02-rf05-machine-learning.md) · [RF03 e RF04](docs/af/rf03-rf04-rag-e-agentes.md) ·
RNF02 e RNF03 nas seções 7 e 8 abaixo.

## 2. Decisão arquitetural: solução híbrida

O caso pede a escolha entre **A - monólito modular híbrido** e **B - microsserviços**. Escolhemos a **híbrida**:

- O **Core** continua um **monólito modular** (cadastro, matrícula, gamificação, ranking). É estável, muda pouco
  e não precisa escalar separado. Quebrá-lo só traria rede, contratos e falhas distribuídas sem ganho.
- As capacidades de **IA viram serviços independentes**, porque são exatamente elas que têm ciclo de evolução,
  carga e falhas diferentes (RNF04): `competencia-service` (ML), `orientacao-service` (RAG e agentes, Spring AI),
  `ml-service` + `ml-worker` (Python) e `ia-service` (recuperação de documentos).
- Um **Spring Cloud Gateway** é a porta única de entrada e o ponto de segurança (RNF03).

| Critério | Como a híbrida atende |
|---|---|
| Modularidade | Módulos no Core (verificados por ArchUnit) e serviços com fronteira por capacidade de IA |
| Acoplamento | IA fala com o Core só por contrato REST e eventos; cair a IA não derruba cadastro e consulta |
| Escalabilidade | Classificação (RNF01) e LLM escalam separados; o LLM lento não disputa threads com a classificação |
| Manutenção | Arquitetura hexagonal em cada serviço novo; prompts e modelos versionados no próprio serviço |
| Complexidade operacional | Um `docker compose`, um PostgreSQL (schema por serviço), um RabbitMQ, CI único (RNF05) |

---

## 3. Arquitetura C4

Notação C4 desenhada em Mermaid: pessoas em azul escuro, contêineres em azul, bancos e filas em verde,
sistemas externos em cinza. As caixas tracejadas são as **fronteiras de implantação**.

### 3.1 Nível 1 - Contexto

```mermaid
flowchart TB
    colab["👤 Colaborador<br/>[Pessoa]<br/>Faz avaliações, recebe recomendações<br/>e aprova as ações do agente"]
    gestor["👤 Gestor de desenvolvimento<br/>[Pessoa]<br/>Cadastra, pede retreino do modelo<br/>e audita os agentes"]
    evoluia["EvoluIA<br/>[Sistema de software]<br/>Educação corporativa com ML, RAG e agentes de IA"]
    llm["Provedor de LLM<br/>[Sistema externo]<br/>Google Gemini via API compatível com OpenAI"]

    colab -- "Usa (HTTPS)" --> evoluia
    gestor -- "Administra e audita (HTTPS)" --> evoluia
    evoluia -- "Gera recomendações e planos<br/>(REST/JSON, dados pessoais mascarados)" --> llm

    classDef pessoa fill:#08427b,stroke:#052e56,color:#fff
    classDef sistema fill:#1168bd,stroke:#0b4884,color:#fff
    classDef externo fill:#999,stroke:#6b6b6b,color:#fff
    class colab,gestor pessoa
    class evoluia sistema
    class llm externo
```

### 3.2 Nível 2 - Contêineres (com os limites de implantação)

```mermaid
flowchart TB
    colab["👤 Colaborador / Gestor<br/>[Pessoa]"]
    llm["Provedor de LLM<br/>[Sistema externo: Gemini]"]

    subgraph host["Limite de implantação: docker compose (rede app_net)"]
        front["Front-end<br/>[Contêiner: Nginx + Vue 3]<br/>Telas por requisito; repassa /api ao gateway"]
        gw["API Gateway<br/>[Contêiner: Spring Cloud Gateway]<br/>Login JWT, papéis por rota, roteamento,<br/>propaga a identidade"]

        subgraph negocio["Núcleo de negócio (monólito modular)"]
            core["Core<br/>[Contêiner: Spring Boot 4]<br/>RF01 cadastro e consulta, matrícula,<br/>gamificação, ranking"]
        end

        subgraph ia["Serviços de IA (evolução independente - RNF04)"]
            comp["competencia-service<br/>[Contêiner: Spring Boot 3, hexagonal]<br/>RF02 classificação · RF05 acompanhamento<br/>RNF02 outbox de treinamento"]
            orient["orientacao-service<br/>[Contêiner: Spring Boot 3 + Spring AI]<br/>RF03 RAG · RF04 agentes · RNF03 guardião"]
            ml["ml-service<br/>[Contêiner: FastAPI + scikit-learn]<br/>Inferência da regressão logística"]
            worker["ml-worker<br/>[Contêiner: Python + Pika]<br/>Treina e publica novas versões"]
            iasvc["ia-service<br/>[Contêiner: FastAPI]<br/>Recuperação BM25 dos documentos"]
        end

        pg[("PostgreSQL 16<br/>[Banco de dados]<br/>schemas: public (Core),<br/>competencia, orientacao")]
        mq[("RabbitMQ<br/>[Broker de mensagens]<br/>ml.treinamento.solicitacoes (+DLQ)<br/>ml.treinamento.eventos<br/>notificacoes.curso-concluido")]
        vol[("Volume ml_models<br/>[Armazenamento]<br/>modelo + métricas")]
        obs["Prometheus + Grafana<br/>[Contêineres: observabilidade]"]
        notif["notificacao-worker<br/>[Contêiner: Python] (AC2)"]
    end

    colab -- "HTTPS" --> front
    front -- "REST /api (JWT)" --> gw
    gw -- "REST" --> core
    gw -- "REST" --> comp
    gw -- "REST" --> orient
    comp -- "REST síncrono (timeout 1,5 s)" --> ml
    comp -- "AMQP: publica solicitação (publisher confirm)" --> mq
    mq -- "AMQP: entrega pedido (ACK manual)" --> worker
    worker -- "AMQP: eventos de progresso" --> mq
    mq -- "AMQP: eventos" --> comp
    worker -- "grava modelo" --> vol
    ml -- "lê modelo" --> vol
    orient -- "REST: nível atual" --> comp
    orient -- "REST: busca documentos" --> iasvc
    orient -- "REST: catálogo e matrícula aprovada" --> core
    orient -- "HTTPS: Spring AI" --> llm
    core -- "JDBC" --> pg
    comp -- "JDBC" --> pg
    orient -- "JDBC" --> pg
    core -- "AMQP" --> mq
    mq -- "AMQP" --> notif
    obs -. "scrape /actuator/prometheus" .-> core
    obs -. "scrape" .-> comp

    classDef pessoa fill:#08427b,stroke:#052e56,color:#fff
    classDef container fill:#438dd5,stroke:#2e6295,color:#fff
    classDef dado fill:#2e8b57,stroke:#1f5f3b,color:#fff
    classDef externo fill:#999,stroke:#6b6b6b,color:#fff
    class colab pessoa
    class front,gw,core,comp,orient,ml,worker,iasvc,obs,notif container
    class pg,mq,vol dado
    class llm externo
    style host stroke-dasharray: 6 4
    style ia stroke-dasharray: 3 3
    style negocio stroke-dasharray: 3 3
```

O que é exposto: só front (3000), gateway (8080) e os painéis de operação. Core, serviços de IA, PostgreSQL e
RabbitMQ ficam **apenas na rede interna**; não dá para chamar um serviço sem passar pelo gateway.

### 3.3 Nível 3 - Componentes do `orientacao-service` (RF03, RF04, RNF03)

```mermaid
flowchart TB
    gw["API Gateway"]
    subgraph orient["orientacao-service [Spring Boot + Spring AI] - arquitetura hexagonal"]
        subgraph entrada["Adapters de entrada"]
            rc["RecomendacaoController<br/>[REST]"]
            ac["AgenteController<br/>[REST]"]
            audc["AuditoriaController<br/>[REST, só gestor]"]
            idr["IdentidadeConfig<br/>[resolve X-Usuario-*]"]
        end
        subgraph app["Aplicação (Java puro)"]
            rag["RecomendacaoService<br/>[caso de uso RF03]"]
            coord["AgenteCoordenadorService<br/>[caso de uso RF04]"]
            guard["GuardiaoDeFerramentas<br/>[RNF03: papel + dono + consentimento]"]
            prot["GeradorDeTextoProtegido<br/>[RNF03: mascara PII e prompt injection]"]
        end
        subgraph dominio["Domínio"]
            dom["SessaoAgente · PassoPlano · Ferramenta<br/>Escopo · Recomendacao · RegistroAuditoria"]
        end
        subgraph saida["Adapters de saída"]
            ai["SpringAiGeradorAdapter<br/>[ChatClient]"]
            docs["IaServiceDocumentosAdapter<br/>[REST]"]
            cat["CoreCatalogoAdapter / CoreMatriculasAdapter<br/>[REST]"]
            niv["CompetenciaNivelAdapter<br/>[REST]"]
            jpa["SessaoAgenteJpaAdapter / AuditoriaJpaAdapter<br/>[JPA]"]
        end
    end
    gw --> rc & ac & audc
    rc --> rag
    ac --> coord
    coord --> rag
    coord --> guard
    rag --> prot
    coord --> prot
    prot --> ai
    rag --> docs & cat & niv
    coord --> cat & niv & jpa
    guard --> jpa
    rag & coord & guard --> dom
    ai --> llm["LLM externo"]
    jpa --> pg[("PostgreSQL schema orientacao")]

    classDef c fill:#85bbf0,stroke:#5d82a8,color:#000
    class rc,ac,audc,idr,rag,coord,guard,prot,dom,ai,docs,cat,niv,jpa c
```

### 3.4 Nível 3 - Componentes do `competencia-service` (RF02, RF05, RNF02)

```mermaid
flowchart LR
    gw["API Gateway"]
    subgraph comp["competencia-service [Spring Boot] - hexagonal"]
        cc["CompetenciaController<br/>TreinamentoController<br/>[REST]"]
        lis["EventosTreinamentoListener<br/>[AMQP consumer]"]
        rep["RepublicadorDeTreinamentos<br/>[@Scheduled - relay do outbox]"]
        cls["ClassificacaoService<br/>[caso de uso RF02]"]
        tre["TreinamentoService<br/>[casos de uso RNF02 e RF05]"]
        dom["Domínio: AvaliacaoCompetencia · Classificacao<br/>SolicitacaoTreinamento (máquina de estados)"]
        mla["FastApiClassificadorAdapter<br/>[REST, timeout 1,5 s]"]
        pub["RabbitTreinamentoPublisher<br/>[AMQP, publisher confirm]"]
        jpa["Adapters JPA<br/>[avaliações, solicitações, eventos]"]
    end
    gw --> cc
    cc --> cls & tre
    lis --> tre
    rep --> tre
    cls --> dom
    tre --> dom
    cls --> mla --> ml["ml-service"]
    tre --> pub --> mq[("RabbitMQ")]
    mq --> lis
    cls & tre --> jpa --> pg[("PostgreSQL schema competencia")]
```

### 3.5 Visão dinâmica - pedido de retreino com o ML fora do ar (RNF02 + RF05)

```mermaid
sequenceDiagram
    actor G as Gestor
    participant GW as Gateway
    participant CS as competencia-service
    participant DB as PostgreSQL
    participant MQ as RabbitMQ
    participant W as ml-worker
    G->>GW: POST /api/treinamentos (papel GESTOR)
    GW->>CS: com X-Usuario-Login=gestor
    CS->>DB: grava RECEBIDA (outbox)
    CS->>MQ: publica (mensagem persistente) e espera o confirm
    alt broker no ar
        MQ-->>CS: confirm -> status NA_FILA
    else broker fora do ar
        CS-->>CS: fica RECEBIDA, e o relay tenta de novo a cada 5 s
    end
    CS-->>G: 202 Accepted (na hora)
    Note over MQ,W: ml-worker fora do ar: a mensagem espera na fila durável
    W->>MQ: volta, consome (prefetch 1)
    W->>MQ: eventos EM_TREINAMENTO 5..85%, CONCLUIDA 100%
    W->>MQ: ACK só depois de publicar o modelo
    MQ->>CS: eventos -> linha do tempo do RF05
```

### 3.6 Nível 4 - Código (organização hexagonal dos serviços novos)

```
br.edu.evoluia.<servico>/
├── domain/                     regras de negócio puras (sem Spring, sem JPA)
├── application/
│   ├── port/in/                casos de uso que o mundo externo pode chamar
│   ├── port/out/               o que o caso de uso precisa (ML, LLM, banco, broker)
│   ├── service/                implementação dos casos de uso (Java puro)
│   └── seguranca/              (orientacao) guardião, identidade e proteção de dados
├── adapter/
│   ├── in/web | in/messaging | in/agendamento
│   └── out/http | out/ml | out/ai | out/messaging | out/persistence
└── config/                     único lugar que liga casos de uso e adapters
```

---

## 4. Microsserviços e API Gateway

- **Por serviço, uma capacidade**: classificação (RF02/RF05) e orientação com IA (RF03/RF04) têm deploy,
  escala e falha próprios. O LLM pode levar segundos; a classificação precisa responder rápido (RNF01). Juntos no
  mesmo processo, um disputaria threads com o outro.
- **Banco lógico por serviço**: cada serviço só enxerga o seu schema (`competencia`, `orientacao`); o Core é dono
  de colaboradores, cursos e matrículas e os outros pedem esses dados por REST. Um único PostgreSQL mantém o
  custo baixo (RNF05).
- **Spring Cloud Gateway** (`gateway/`): ponto único de entrada. Roteia `/api/usuarios|cursos|matriculas|ranking`
  → Core, `/api/competencias|treinamentos` → competencia-service, `/api/orientacao` → orientacao-service. Também
  emite e valida o JWT, aplica regras de papel por rota e repassa a identidade (`X-Usuario-Login`,
  `X-Usuario-Papel`, `X-Colaborador-Id`), apagando antes qualquer cabeçalho forjado pelo cliente.
- **Comunicação leste-oeste** (entre serviços) é direta na rede interna, sem passar pelo gateway, sempre com
  timeout.

## 5. Arquitetura hexagonal

Os serviços novos usam Ports & Adapters (seção 3.6). Exemplos concretos:

- `ClassificacaoService` depende de `ClassificadorDeCompetenciaPort`; quem implementa é o
  `FastApiClassificadorAdapter`. Trocar o modelo ou o protocolo muda só o adapter.
- `RecomendacaoService` depende de `GeradorDeTextoPort`; o `SpringAiGeradorAdapter` usa o Spring AI, e o
  `GeradorDeTextoProtegido` decora a porta para aplicar o RNF03 sem o caso de uso saber.
- Os testes provam o isolamento: casos de uso testados com dublês em memória e `ArquiteturaHexagonalTest`
  (ArchUnit) quebra o build se o domínio importar Spring ou se a aplicação importar um adapter.
- O Core mantém o monólito modular da AC2 (ADR-001/002), com Ports & Adapters na gamificação.

## 6. Comunicação síncrona e assíncrona

| Interação | Tipo | Por quê |
|---|---|---|
| Front → Gateway → serviços | REST síncrono | O usuário espera a resposta na tela |
| competencia-service → ml-service (`/predict`) | **REST síncrono**, timeout 1,5 s | Classificação é rápida (ms) e precisa de resposta imediata (RNF01); se falhar, 503 na hora |
| orientacao-service → ia-service, Core, competencia-service | REST síncrono com timeout | O RAG precisa dos trechos e do catálogo para montar a resposta agora |
| orientacao-service → LLM (Spring AI) | REST síncrono, retry 2x + fallback | A recomendação é exibida na hora; se o LLM falhar, cai no modo extrativo |
| competencia-service → RabbitMQ → ml-worker | **Assíncrono (AMQP)** | Treinar leva tempo e o ML pode estar fora do ar (RNF02): fila durável, outbox, ACK manual, DLQ |
| ml-worker → RabbitMQ → competencia-service | **Assíncrono (eventos)** | O andamento do treino (RF05) chega quando acontece, sem polling no ML |
| Core → RabbitMQ → notificacao-worker | Assíncrono (AC2) | Notificação é secundária; não pode travar a conclusão do curso |

Regra usada: **REST quando o usuário precisa da resposta para continuar; mensageria quando o trabalho é
demorado, pode esperar ou o consumidor pode estar indisponível.**

## 7. RNF02 - treinamento resiliente (Matheus)

1. **Outbox**: o pedido é gravado como `RECEBIDA` antes de qualquer contato com o broker. Responde **202** na hora.
2. **Publisher confirm**: só vira `NA_FILA` quando o RabbitMQ confirma que guardou a mensagem persistente.
3. **Relay**: `RepublicadorDeTreinamentos` reenvia a cada 5 s o que ficou `RECEBIDA` (broker fora do ar).
4. **Fila durável + ACK manual**: com o `ml-worker` parado, as mensagens ficam em `Ready`; quando ele volta,
   processa uma por vez (`prefetch 1`) e só confirma depois de publicar o modelo.
5. **DLQ**: mensagem inválida ou treino com erro vai para `ml.treinamento.solicitacoes.dlq`, sem travar a fila.
6. Quem publica é o Spring Boot (não o FastAPI), então nem o `ml-service` precisa estar no ar para aceitar pedidos.

Demonstração: `docker compose stop ml-worker ml-service` → pedir treino na tela (fica `NA_FILA`, `Ready = 1` no
RabbitMQ) → `docker compose start ml-service ml-worker` → a barra de progresso anda até `CONCLUIDA`.

## 8. RNF03 - proteção de dados e controle de acesso dos agentes (Matheus)

| Camada | Controle |
|---|---|
| Gateway | Login com JWT HS256 (senhas em BCrypt), 401 sem token, papéis por rota (treino, auditoria e cadastro só GESTOR), identidade propagada e cabeçalhos forjados descartados |
| Serviços | Exigem a identidade do gateway (401 sem ela); colaborador só acessa os próprios dados (403) |
| Agentes | `GuardiaoDeFerramentas`: o LLM só propõe; a decisão é por papel, dono do dado e consentimento. Gestor consulta mas não autoriza alterações; só o dono aprova ações |
| Auditoria | Toda decisão (permitida, negada, aprovada, rejeitada) gravada em `auditoria_agentes`; aba exclusiva do gestor |
| LLM externo | `GeradorDeTextoProtegido` mascara e-mail, CPF e telefone e remove frases de *prompt injection* dos trechos antes de qualquer envio |
| Segredos | Chave do LLM e segredo do JWT só no `.env` (fora do git) |

## 9. Requisitos arquiteturalmente significativos (ASRs) e ADR

| ASR | Decisão que ele forçou |
|---|---|
| **RNF04** - evolução independente da IA | Organização: IA em serviços próprios, fora do Core; gateway para esconder a topologia do front |
| **RNF02** - aceitar treino com ML fora do ar | Integração: RabbitMQ com outbox, fila durável, ACK manual e DLQ, publicado pelo Spring Boot |
| **RNF03** - dados pessoais e acesso dos agentes | Segurança: JWT no gateway, guardião fora do LLM, aprovação humana, auditoria e mascaramento |

**ADR-007 - Arquitetura híbrida para a AF**

| Campo | Registro |
|---|---|
| Contexto | Equipe pequena e custo controlado (RNF05), mas IA com ciclo e carga próprios (RNF04), treino demorado e falível (RNF02), classificação sob carga (RNF01) e agentes acessando dados pessoais (RNF03). |
| Decisão | Manter o Core como monólito modular e extrair só as capacidades de IA para serviços independentes atrás de um Spring Cloud Gateway; REST para respostas imediatas e RabbitMQ para treino e eventos. |
| Justificativa | Isola o que muda e falha diferente sem distribuir o que é estável; o gateway centraliza entrada e segurança. |
| Consequências / trade-offs | Mais contêineres (15) e contratos REST para manter; consistência entre serviços é eventual (ex.: nível no RAG); um PostgreSQL compartilhado é ponto único de falha, aceito pelo custo. |

Os ADRs 001 a 006 da AC2 continuam válidos e estão em [docs/arquitetura/README.md](docs/arquitetura/README.md).

## 10. Qualidade: testes, CI e observabilidade

| Serviço | Testes | Destaques |
|---|---|---|
| core | 54 | TDD da AC1, ArchUnit dos módulos, seed da AF |
| gateway | 6 | Rotas, login, 401/403 por papel, cabeçalho forjado, token adulterado |
| competencia-service | 26 | Domínio, outbox sem broker, eventos fora de ordem, ArchUnit, timeout com ML falso |
| orientacao-service | 29 | RAG, anti-alucinação, fallback, agente, aprovação, RNF03, mascaramento, ArchUnit |
| ml-service | 11 | Treino 70/15/15, API, worker (ACK, DLQ, eventos) |
| ia-service | 10 | Endpoints da AC2 + busca BM25 |

O GitHub Actions roda tudo a cada push e pull request (`.github/workflows/testes.yml`). Teste de carga do RNF01:
`docker compose --profile carga run --rm carga`. Métricas no Prometheus/Grafana (AC2) mais o p95 da classificação.

## 11. Limitações

- Dados de treino **sintéticos**: o modelo demonstra o fluxo de ML, não deve classificar pessoas reais.
- Recuperação lexical (BM25), sem embeddings; sinônimos que não aparecem nos documentos não são encontrados.
- O LLM depende de chave e de cota do provedor; sem eles o RAG e o agente usam o fallback extrativo.
- Usuários de demonstração no gateway; em produção o login viria de um provedor de identidade (OIDC).
- A confiança nos cabeçalhos de identidade depende do isolamento da rede; em produção usaríamos mTLS entre serviços.
- O Core legado ainda não faz autorização por recurso (confia no gateway) e todos os serviços dividem um PostgreSQL.
- RNF01 medido em uma máquina só, sem Docker; precisa ser repetido no ambiente real.
- Sessões do agente guardadas como JSON (bom para PoC, ruim para relatórios).

## 12. Considerações finais

A AF fechou o ciclo começado na AC1: das regras de negócio com TDD, passando pelas decisões arquiteturais da AC2,
até uma plataforma com ML, RAG e agentes rodando com um único comando. A escolha mais importante foi **não**
transformar tudo em microsserviços: separamos só o que tinha motivo para ser separado, e cada separação está
amarrada a um requisito (RNF02, RNF03, RNF04) e coberta por testes. Os próximos passos naturais são
embeddings com pgvector no RAG, OIDC no login, mTLS entre serviços e dados reais e anonimizados para o modelo.

## Histórico

- AC1: [malcantara-dev/devops-ac1-atdd](https://github.com/malcantara-dev/devops-ac1-atdd) - ATDD/TDD e o MVP.
- AC2: [malcantara-dev/devops-ac2-architecture-lab](https://github.com/malcantara-dev/devops-ac2-architecture-lab) - seis desafios de arquitetura (tag `ac2-final`).
- Documentação original da AC1: [docs/ac1/README.md](docs/ac1/README.md).
