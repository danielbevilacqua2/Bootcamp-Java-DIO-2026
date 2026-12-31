# Bootcamp Itaú — Java com Inteligência Artificial (DIO 2026)

Monorepo de projetos práticos desenvolvidos durante o **Bootcamp Itaú — Java com Inteligência Artificial (DIO 2026)**, seguindo engenharia orientada a especificações (**Spec-Driven Development — SDD**), qualidade pelo **Modelo V (`/qa-sdd`)** e stack moderna em **Java 25 + Spring Boot 4.2.1**.

---

## Projetos do Portfólio

| # | Projeto | Stack Principal | Status | Destaques Técnicos |
| :--- | :--- | :--- | :--- | :--- |
| **1** | [`design-patterns-gof-spring/`](./design-patterns-gof-spring) | Java 25, Spring Boot `4.2.1`, Maven, Docker | **Concluído** | Evolução prática **GoF (Java puro) → Spring (IoC/DI + AOP)**, `ProblemDetail` RFC 7807, **28/28 testes (50/50)**, `Dockerfile` multi-stage *non-root*, documentação Mermaid + ADR e fechamento formal SDD + QA. |
| **2** | [`api-reconhecimento-fala/`](./api-reconhecimento-fala) | Java 25, Spring Boot `4.2.1`, `RestClient`, Groq Whisper, Docker | **Concluído** | API REST **Áudio → Texto (Speech-to-Text)** com provedor `stub` offline padrão + `GroqSpeechClient` (`whisper-large-v3-turbo`) via `@ConditionalOnProperty`, timeouts obrigatórios, RFC 7807 (`400`/`413`/`502`/`504`), testes 100% offline (50/50) e fechamento formal SDD + QA. |

---

## Estrutura do Monorepo

```text
Bootcamp Java Itaú 2026/
├── .gitignore
├── README.md
├── design-patterns-gof-spring/
│   ├── pom.xml
│   ├── Dockerfile
│   ├── README.md
│   ├── specs/design-patterns/   # requirements.md, design.md, tasks.md (SDD)
│   └── docs/qa/                 # plano-de-teste, casos-de-teste, incidentes, sumario-testes
└── api-reconhecimento-fala/
    ├── pom.xml
    ├── Dockerfile
    ├── .env.example
    ├── README.md
    ├── specs/speech-to-text/    # requirements.md, design.md, tasks.md (SDD)
    └── docs/qa/                 # plano-de-teste, casos-de-teste, incidentes, sumario-testes
```

---

## Como Executar os Projetos

```bash
# Projeto 1 — Design Patterns: GoF ao Spring Framework
cd design-patterns-gof-spring && mvn clean test

# Projeto 2 — API Inteligente de Reconhecimento de Fala (100% offline)
cd ../api-reconhecimento-fala && mvn clean test
```
