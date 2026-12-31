# Plano de Teste — Design Patterns: GoF ao Spring Framework

- **ID do Plano:** `PT-DESIGN-PATTERNS-v1.0`
- **Versão da Spec (`requirements.md` / `design.md`):** `v1.0` (Java 25 + Spring Boot 4.2.1)
- **Objetivo:** Validar a aderência da iteração aos requisitos funcionais (`RF-001` a `RF-004`), não funcionais (`RNF-001` a `RNF-003`) e requisitos inversos (`RI-001` a `RI-003`) seguindo a regra 50/50 do Modelo V.

---

## Escopo

- **Recursos a Serem Testados:**
  - `RF-001` — Camada GoF pura (`ConfiguracaoGofSingleton`, `EmailGofStrategy`, `SmsGofStrategy`, `PedidoGofFacade`).
  - `RF-002` — Camada Spring IoC/DI + AOP (`NotificacaoStrategy`, `EmailSpringStrategy`, `SmsSpringStrategy`, `WhatsAppSpringStrategy`, `PedidoSpringFacade`, `LogExecucaoAspect`).
  - `RF-003` — API REST `POST /api/pedidos` (`PedidoController`, `PedidoRequest`, `PedidoResponse`, `GlobalExceptionHandler` com `ProblemDetail` RFC 7807).
  - `RF-004` — Documentação técnica (`README.md` com Mermaid, tabela comparativa e ADR).
  - `RNF-001` — Stack Java 25 (`release 25`, `surefire` `-XX:+EnableDynamicAgentLoading -Xshare:off`), Spring Boot `4.2.1` modularizado, sem Lombok.
  - `RNF-002` — Cobertura 50/50 com JUnit 5 + MockMvc + captura de log AOP.
  - `RNF-003` — `Dockerfile` *multi-stage* `eclipse-temurin:25` (*non-root*), `.dockerignore` e `.gitignore`.
  - `RI-001` — Zero imports `org.springframework.*` no pacote `gof/`.
  - `RI-002` — Ausência de `if/else` ou `switch` na `PedidoSpringFacade`.
  - `RI-003` — Ausência de stack trace na resposta REST e proibição de HTTP 500 para canal inválido ou payload malformado.
- **Recursos a Não Serem Testados (com justificativa):**
  - Testes de carga/estresse (JMeter) — não há RNF de throughput/latência sob carga nesta entrega.
  - Persistência em banco de dados — domínio *stateless* em memória conforme `design.md`.

---

## Estratégia e Níveis

| Nível / Tipo | Técnica | Ferramenta | Critério de Cobertura |
| :--- | :--- | :--- | :--- |
| Unidade (`gof/`) | Caixa Branca + Concorrência | JUnit 5 (`GofPatternsTest`) | Unicidade Singleton (`assertSame` + 16 threads), estratégias, exceções e auditoria `RI-001` |
| Integração (`spring/`) | Caixa Cinza (Spring Context + AOP) | Spring Boot Test + `OutputCaptureExtension` (`PedidoSpringFacadeTest`) | Proxy AOP, despacho por `Map` imutável, logs `SUCESSO`/`ERRO`, exceções e auditoria `RI-002` |
| Contrato REST (`api/`) | Caixa Preta (50/50) | MockMvc (`spring-boot-starter-webmvc-test`, `PedidoControllerTest`) | 100% dos canais válidos (`200`) e cenários inválidos (`400` RFC 7807 sem `trace`) |
| Regressão / Fumaça | Automatizada | `mvn clean test` (Surefire 3.6.1) | 100% de passagem, 0 falhas, 0 erros |

---

## Critérios de Controle

- **Entrada:** `requirements.md`, `design.md` e `tasks.md` aprovados e compilação Java 25 limpa (`mvn test-compile`).
- **Saída (Conclusão):** 100% dos CTs executados e aprovados, 0 defeitos `Críticos` ou `Alto Risco` abertos.
- **Suspensão:** Falha de compilação ou falha bloqueadora na inicialização do contexto Spring Boot 4.2.1.
- **Retomada:** Correção aplicada + reexecução completa de `mvn clean test` com 100% de aprovação.

---

## Ambiente, Massa de Dados e Riscos

- **Ambiente:** Windows 11, OpenJDK Temurin 25.0.5.1, Apache Maven 3.10.2, Spring Boot `4.2.1` (`spring-boot-starter-webmvc`, `validation`, `aspectj`, `test`, `webmvc-test`).
- **Massa de Dados:**
  - *Válidos:* canais `EMAIL`, `SMS`, `WHATSAPP` (maiúsculas e minúsculas), destinatários e itens variados.
  - *Inválidos / Limites:* canais inexistentes (`WHATSAPP` na camada GoF, `TELEGRAM` e `POMBO_CORREIO` na camada Spring/API), strings nulas (`null`), vazias (`""`), espaços em branco (`"   "`, `"\t\n"`), objeto JSON vazio (`{}`) e JSON sintaticamente malformado (`{ "canal": "EMAIL", `).
- **Riscos e Contingências:**
  - *Mudança de pacotes no Spring Boot 4:* mitigada validando `@AutoConfigureMockMvc` em `org.springframework.boot.webmvc.test.autoconfigure` e `spring-boot-starter-aspectj`.
  - *Precedência de `@RestControllerAdvice`:* mitigada com `@Order(Ordered.HIGHEST_PRECEDENCE)` em `GlobalExceptionHandler`.
