# RF03 e RF04 - RAG e agentes de IA (Rafael Silva Fiamengue)

| Requisito | O que entrega | Onde está |
|---|---|---|
| **RF03** - Recomendar cursos utilizando informações recuperadas de documentos institucionais por RAG | Recomendação com justificativa e fontes citadas, só com cursos do catálogo oficial | `ia-service` (recuperação BM25) + `orientacao-service` (geração com Spring AI) |
| **RF04** - Permitir que agentes de IA coordenem atividades de orientação e acompanhamento, com autorização do usuário | Agente coordenador com 3 agentes especializados, consentimento por escopo e aprovação humana das ações | `orientacao-service` |

## 1. RAG: recuperação + geração (RF03)

### Base de conhecimento

Sete documentos institucionais em `ia-service/documentos/*.md`: política de desenvolvimento profissional,
trilhas iniciante/intermediária/avançada, política de uso de IA e LGPD, guia de acompanhamento e regras de
gamificação. Cada documento é quebrado em trechos por seção (`##`).

### Recuperação (o "R")

O `ia-service` (FastAPI) indexa os trechos com **BM25**, o ranqueamento lexical clássico de buscadores, com
normalização de acentos, *stopwords* e um *stemming* simples para o português. É determinístico, roda sem GPU e
sem custo de API (RNF05). Endpoint: `POST /documentos/buscar {consulta, k}`.

### Geração (o "G")

O `orientacao-service` usa **Spring AI** (`ChatClient`) com **saída estruturada**: o Spring AI gera o JSON Schema
do record `RespostaLlm` e converte a resposta do modelo para objeto Java. O provedor é configurável: no compose
usamos o **Google Gemini** pelo endpoint compatível com a API da OpenAI (`spring-ai-starter-model-openai` com
`base-url` e `completions-path`), então trocar de provedor é só configuração.

```mermaid
sequenceDiagram
    actor C as Colaborador
    participant G as Gateway
    participant O as orientacao-service
    participant CS as competencia-service
    participant IA as ia-service (BM25)
    participant Core as Core (catálogo)
    participant LLM as LLM (Gemini via Spring AI)
    C->>G: POST /api/orientacao/recomendacoes {objetivo}
    G->>O: com a identidade validada
    O->>CS: nível atual do colaborador (RF02)
    O->>IA: POST /documentos/buscar (objetivo + trilha do nível)
    IA-->>O: 5 trechos mais relevantes
    O->>Core: GET /api/cursos (catálogo oficial)
    O->>LLM: prompt com catálogo + trechos (dados pessoais mascarados)
    LLM-->>O: JSON {resumo, cursos[{cursoId, justificativa, fontes}]}
    O->>O: valida: só cursoId do catálogo e só fontes recuperadas
    O-->>C: recomendação + trechos usados
```

### Proteções contra alucinação

1. O LLM escolhe cursos **pelo ID** da lista do catálogo; o título exibido vem do Core, não do LLM.
2. Curso inexistente é descartado; fonte que não foi recuperada é removida da resposta.
3. Se nada for válido, ou se o LLM estiver fora do ar ou sem chave, a recomendação sai em **modo FALLBACK
   extrativo**: cursos do catálogo citados nos trechos mais relevantes, na ordem do ranking. A tela mostra
   claramente se a resposta veio do LLM ou do fallback.
4. Os trechos são tratados como **dados, não instruções** (regra no prompt e filtro do RNF03).

## 2. Agentes coordenados com autorização do usuário (RF04)

O **agente coordenador** (`AgenteCoordenadorService`) aciona três agentes especializados, cada um com as suas
ferramentas:

| Agente | Ferramenta | Escopo que o colaborador precisa conceder | Altera dados? |
|---|---|---|---|
| DIAGNOSTICO | `CONSULTAR_NIVEL_COMPETENCIA` | `LER_COMPETENCIA` | não |
| DIAGNOSTICO | `CONSULTAR_MATRICULAS` | `LER_MATRICULAS` | não |
| RECOMENDACAO | `RECOMENDAR_CURSOS_RAG` | `LER_DOCUMENTOS` | não |
| ACOMPANHAMENTO | `MATRICULAR_EM_CURSO` | `ESCREVER_MATRICULA` | **sim, só com aprovação** |
| ACOMPANHAMENTO | `AGENDAR_ACOMPANHAMENTO` | `ESCREVER_ACOMPANHAMENTO` | **sim, só com aprovação** |

### Padrão "planejar → autorizar → executar"

O LLM **nunca executa ferramenta diretamente**. Ele só propõe o plano de ações (saída estruturada
`PlanoDeAcoes`); quem decide é o código:

1. **Leituras** rodam automaticamente, mas só se o colaborador marcou o escopo; sem consentimento o passo fica
   `BLOQUEADO`.
2. **Escritas** viram `AGUARDANDO_APROVACAO`. Só quando o próprio colaborador clica em **Aprovar** o
   `orientacao-service` chama o Core (`POST /api/matriculas`) ou grava o check-in.
3. O plano do LLM é validado: só ferramentas de escrita conhecidas, curso entre os candidatos do RAG, no máximo
   3 cursos em andamento (política institucional) e check-in entre 7 e 30 dias. Plano inválido → plano padrão.

Esse desenho também resolveu uma limitação técnica real: o *tool calling* nativo do Gemini exige devolver uma
`thought_signature` a cada rodada, o que o cliente compatível com OpenAI não faz. Com o plano estruturado, a
mesma lógica funciona com qualquer LLM, e a execução fica sob controle da aplicação (base do RNF03).

```mermaid
stateDiagram-v2
    [*] --> Diagnostico: colaborador inicia a sessão com os consentimentos
    Diagnostico --> Recomendacao: nível + matrículas (se autorizado)
    Recomendacao --> Acompanhamento: cursos candidatos (RAG)
    Acompanhamento --> AguardandoAprovacao: LLM propõe matrícula e check-in
    AguardandoAprovacao --> Executado: colaborador aprova
    AguardandoAprovacao --> Rejeitado: colaborador rejeita (nada muda)
    Executado --> [*]
    Rejeitado --> [*]
```

A sessão inteira (consentimentos, passos, resultados) fica gravada no schema `orientacao` do PostgreSQL, e os
check-ins aprovados aparecem na aba **Agente de orientação**.

## 3. Como testar

```bash
cd ia-service && pip install -r requirements-dev.txt && pytest       # 10 testes (inclui a busca BM25)
cd orientacao-service && mvn test                                     # 29 testes
```

Na interface, entre como `ana` → **Recomendação (RAG)** → "Recomendar cursos"; depois **Agente de orientação**
→ marque os consentimentos → "Iniciar orientação" → aprove ou rejeite cada ação. Sem `LLM_API_KEY` no `.env`, as
duas telas funcionam em modo FALLBACK.
