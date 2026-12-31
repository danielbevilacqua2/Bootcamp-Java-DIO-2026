# Plano de Execução (`tasks.md`) — Design Patterns: GoF ao Spring Framework

**Módulo:** `design-patterns-gof-spring`  
**Stack Alvo:** Java 25 (`release 25`) + **Spring Boot 4.2.1** (starters modularizados)  
**Baseado em:** [requirements.md](requirements.md) e [design.md](design.md)

---

## Tarefas Sequenciais

- [x] **Task 1: Migrar `pom.xml` para Spring Boot `4.2.1` + starters modularizados e plugins Java 25**
  - **Arquivos:** `pom.xml`, `src/main/resources/application.yml`
  - **Requisitos:** `RNF-001`, `RI-003`
  - **Ação:** Atualizar `spring-boot-starter-parent` para `4.2.1`, substituir starters para o formato modularizado (`spring-boot-starter-webmvc`, `spring-boot-starter-validation`, `spring-boot-starter-aspectj`, `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`), configurar `maven-compiler-plugin` com `<release>25</release>` e `maven-surefire-plugin` com `<argLine>-XX:+EnableDynamicAgentLoading -Xshare:off</argLine>`, mantendo sem Lombok.
  - **Critério de conclusão:** `mvn test-compile` resolve todas as dependências do Spring Boot 4.2.1 e compila com Java 25 sem erros.

- [x] **Task 2: Validar camada GoF pura (`gof/`)**
  - **Arquivos:** `src/main/java/com/dio/designpatterns/gof/ConfiguracaoGofSingleton.java`, `NotificacaoGofStrategy.java`, `EmailGofStrategy.java`, `SmsGofStrategy.java`, `ResultadoPedidoGof.java`, `PedidoGofFacade.java`
  - **Requisitos:** `RF-001`, `RI-001`, `RNF-001`
  - **Ação:** Confirmar Double-Checked Locking (`volatile` + `synchronized`), getters explícitos, mapa manual de estratégias, validação de campos obrigatórios e zero imports de `org.springframework.*`.
  - **Critério de conclusão:** Todas as classes compilam isoladamente sem dependência do Spring e atendem `RF-001` e `RI-001`.

- [x] **Task 3: Validar camada Spring IoC/DI e AOP (`spring/`) com `spring-boot-starter-aspectj`**
  - **Arquivos:** `src/main/java/com/dio/designpatterns/spring/NotificacaoStrategy.java`, `EmailSpringStrategy.java`, `SmsSpringStrategy.java`, `WhatsAppSpringStrategy.java`, `ResultadoPedidoSpring.java`, `PedidoSpringFacade.java`, `LogExecucaoAspect.java`
  - **Requisitos:** `RF-002`, `RI-002`, `RNF-001`
  - **Ação:** Confirmar injeção de `List<NotificacaoStrategy>` convertida em `Map` imutável, ausência total de `if/else` ou `switch` na `PedidoSpringFacade` e funcionamento da interceptação `@Around` no `LogExecucaoAspect` sob Spring Boot 4.2.1 (`spring-boot-starter-aspectj`).
  - **Critério de conclusão:** Contexto Spring Boot 4.2.1 inicializa com `PedidoSpringFacade` encapsulada por Proxy AOP e 3 canais registrados (`EMAIL`, `SMS`, `WHATSAPP`).

- [x] **Task 4: Validar API REST fina e tratamento RFC 7807 (`api/`) sob Spring Boot 4**
  - **Arquivos:** `src/main/java/com/dio/designpatterns/api/PedidoRequest.java`, `PedidoResponse.java`, `PedidoController.java`, `GlobalExceptionHandler.java`
  - **Requisitos:** `RF-003`, `RI-003`
  - **Ação:** Confirmar `POST /api/pedidos` fino delegando à `PedidoSpringFacade`, Bean Validation em `PedidoRequest` (`record`) e `GlobalExceptionHandler` (`@Order(Ordered.HIGHEST_PRECEDENCE)`) retornando `ProblemDetail` HTTP `400` para validação, `IllegalArgumentException` e JSON malformado, sem stack trace.
  - **Critério de conclusão:** Endpoint responde `200 OK` e `400 Bad Request` (`application/problem+json`) conforme contrato do `design.md`.

- [x] **Task 5: Consolidar testes unitários GoF e auditoria arquitetural (`RI-001`)**
  - **Arquivos:** `src/test/java/com/dio/designpatterns/gof/GofPatternsTest.java`
  - **Requisitos:** `RF-001`, `RNF-002`, `RI-001`
  - **Ação:** Garantir cobertura 50/50 (Singleton `assertSame` + multi-thread, `EMAIL`, `SMS`, canal inexistente, campos nulos/vazios/espaços e teste arquitetural de zero imports Spring em `gof/`).
  - **Critério de conclusão:** `mvn test -Dtest=GofPatternsTest` executa com 100% de aprovação.

- [x] **Task 6: Consolidar testes de integração Spring, AOP e auditoria `RI-002`**
  - **Arquivos:** `src/test/java/com/dio/designpatterns/spring/PedidoSpringFacadeTest.java`
  - **Requisitos:** `RF-002`, `RNF-002`, `RI-002`
  - **Ação:** Garantir cobertura 50/50 (Singleton gerenciado, `AopUtils.isAopProxy`, canais `EMAIL`/`SMS`/`WHATSAPP`, log estruturado AOP para `SUCESSO` e `ERRO`, canal inválido, campos nulos/vazios na Facade e teste arquitetural garantindo ausência de `if/else`/`switch` na `PedidoSpringFacade`).
  - **Critério de conclusão:** `mvn test -Dtest=PedidoSpringFacadeTest` executa com 100% de aprovação.

- [x] **Task 7: Atualizar e consolidar testes de integração REST com MockMvc (`spring-boot-starter-webmvc-test`)**
  - **Arquivos:** `src/test/java/com/dio/designpatterns/api/PedidoControllerTest.java`
  - **Requisitos:** `RF-003`, `RNF-002`, `RI-003`
  - **Ação:** Atualizar import de `@AutoConfigureMockMvc` para o pacote modularizado do Spring Boot 4 (`org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`) e validar HTTP `200` (`EMAIL`, `SMS`, `WHATSAPP`) e HTTP `400` (`ProblemDetail` RFC 7807 sem `trace`) para canal inexistente, campos vazios, campos nulos e JSON malformado.
  - **Critério de conclusão:** `mvn test -Dtest=PedidoControllerTest` executa com 100% de aprovação.

- [x] **Task 8: Atualizar `README.md` e revisar containerização (`Dockerfile`, `.dockerignore`, `.gitignore`)**
  - **Arquivos:** `README.md`, `Dockerfile`, `.dockerignore`, `.gitignore`
  - **Requisitos:** `RF-004`, `RNF-003`
  - **Ação:** Atualizar menções de versão no `README.md` para **Spring Boot 4.2.1** e `spring-boot-starter-aspectj`, mantendo diagrama Mermaid, tabela comparativa GoF vs. Spring, ADR e comandos (`mvn test`, Docker, `curl`), além de validar `Dockerfile` *multi-stage* `eclipse-temurin:25-jdk` -> `eclipse-temurin:25-jre` (*non-root*).
  - **Critério de conclusão:** Documentação e arquivos Docker 100% consistentes com o código.

- [x] **Task 9: Execução completa de regressão e fechamento formal `/qa-sdd`**
  - **Arquivos:** `docs/qa/plano-de-teste.md`, `docs/qa/casos-de-teste.md`, `docs/qa/incidentes.md`, `docs/qa/sumario-testes.md`
  - **Requisitos:** `RNF-002` e rastreabilidade total (`RF-001..004`, `RNF-001..003`, `RI-001..003`)
  - **Ação:** Executar `mvn clean test` (verificando ausência de warnings de agente dinâmico/CDS no Java 25) e emitir o sumário de qualidade `/qa-sdd` com `% Finalização`, cobertura 50/50, rastreabilidade e lições aprendidas.
  - **Critério de conclusão:** `BUILD SUCCESS` com 0 falhas/erros e 100% dos requisitos rastreados.

---

## Verificação Cruzada (100% de Cobertura)

| Requisito | Coberto em `design.md` | Coberto em `tasks.md` |
| :--- | :--- | :--- |
| `RF-001` (Camada GoF) | Seções 1, 2, 3.1, 5 | Tasks 2, 5 |
| `RF-002` (Camada Spring + AOP via `spring-boot-starter-aspectj`) | Seções 1, 2, 3.2, 4, 5 | Tasks 3, 6 |
| `RF-003` (API REST + ProblemDetail) | Seções 1, 2, 3.3, 4, 5 | Tasks 4, 7 |
| `RF-004` (README + Mermaid + ADR) | Seção 5 | Task 8 |
| `RNF-001` (Java 25 `release 25`, surefire `argLine`, Spring Boot `4.2.1` modular, sem Lombok) | Seção 1 | Tasks 1, 2, 3 |
| `RNF-002` (Testes 50/50 + `/qa-sdd`) | Seção 5 | Tasks 5, 6, 7, 9 |
| `RNF-003` (Dockerfile multi-stage non-root + ignores) | Seção 1 | Task 8 |
| `RI-001` (Zero Spring em `gof/`) | Seções 1, 5 | Tasks 2, 5 |
| `RI-002` (Sem `if/else` ou `switch` na `PedidoSpringFacade`) | Seções 4, 5 | Tasks 3, 6 |
| `RI-003` (Sem stack trace / sem HTTP 500 para entrada inválida) | Seções 3.3, 4, 5 | Tasks 1, 4, 7 |
