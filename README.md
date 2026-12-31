# Bootcamp Itaú — Java com Inteligência Artificial (DIO 2026)

Monorepo de projetos práticos desenvolvidos durante o **Bootcamp Itaú — Java com Inteligência Artificial (DIO 2026)**, seguindo engenharia orientada a especificações (**Spec-Driven Development — SDD**), qualidade pelo **Modelo V (`/qa-sdd`)** e stack moderna em **Java 25**.

---

## Projetos do Portfólio

| # | Projeto | Stack Principal | Status | Destaques Técnicos |
| :--- | :--- | :--- | :--- | :--- |
| **1** | [`design-patterns-gof-spring/`](./design-patterns-gof-spring) | Java 25, Spring Boot `4.2.1`, Maven, Docker | **Concluído** | Evolução prática **GoF (Java puro) → Spring (IoC/DI + AOP)**, `ProblemDetail` RFC 7807, **28/28 testes (50/50)**, `Dockerfile` multi-stage *non-root*, documentação Mermaid + ADR e fechamento formal SDD + QA. |
| **2** | Reconhecimento de Fala com Spring AI | Java 25, Spring Boot 4, Spring AI | *Próxima etapa* | Integração de modelos de reconhecimento de fala (Speech-to-Text) e fluxos inteligentes com Spring AI. |

---

## Estrutura do Monorepo

```text
Bootcamp Java Itaú 2026/
├── .gitignore
├── README.md
└── design-patterns-gof-spring/
    ├── pom.xml
    ├── Dockerfile
    ├── README.md
    ├── specs/design-patterns/   # requirements.md, design.md, tasks.md (SDD)
    ├── docs/qa/                 # plano-de-teste.md, casos-de-teste.md, incidentes.md, sumario-testes.md
    └── src/
        ├── main/java/com/dio/designpatterns/
        │   ├── gof/             # Java puro (zero acoplamento Spring)
        │   ├── spring/          # IoC/DI (Map imutável) + AOP (LogExecucaoAspect)
        │   └── api/             # REST fino + Bean Validation + RFC 7807
        └── test/java/com/dio/designpatterns/
```

---

## Como Executar o Projeto 1

```bash
cd design-patterns-gof-spring
mvn clean test
```

Para detalhes completos de arquitetura, diagrama Mermaid, tabela comparativa GoF vs. Spring, ADR e exemplos `curl`/Docker, consulte [design-patterns-gof-spring/README.md](./design-patterns-gof-spring/README.md).
