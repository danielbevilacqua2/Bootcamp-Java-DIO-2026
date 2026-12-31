# Relatório de Incidentes (Defeitos / Bugs)

| ID | CT / Requisito | Versão / Commit | Severidade | Prioridade | Status | Resumo |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `INC-001` | `CT-015`, `CT-016`, `CT-017` / `RF-003` | `v1.0-wip` (pré-commit) | `Médio` | `Alta` | `Fechado` | `ProblemDetailsExceptionHandler` padrão do Spring MVC sobrescrevia o `title` e os detalhes customizados do `GlobalExceptionHandler` |

---

## Detalhamento do Incidente (`INC-001`)

- **Passos para Reprodução:**
  1. Configurar `spring.mvc.problemdetails.enabled: true` em `application.yml`.
  2. Registrar `GlobalExceptionHandler` (`@RestControllerAdvice`) sem anotação de precedência explícita (`@Order`).
  3. Executar `PedidoControllerTest` com payload inválido (`{}`) ou JSON malformado (`{ "canal": "EMAIL", `).
- **Dados de Entrada:** `{}` e `{ "canal": "EMAIL", `
- **Resultado Esperado:** `ProblemDetail` com `title: "Erro de validacao"` (com mapa `erros`) e `title: "Payload malformado"`.
- **Resultado Obtido:** `ProblemDetail` genérico do Spring MVC com `title: "Bad Request"` (sem o mapa `erros` customizado).
- **Evidência:** Saída do Surefire na 1ª execução:
  `JSON path "$.title" expected:<Erro de validacao> but was:<Bad Request>` (3 falhas em `PedidoControllerTest`).
- **Causa Raiz e Correção:** Adicionada anotação `@Order(Ordered.HIGHEST_PRECEDENCE)` em `GlobalExceptionHandler` para garantir precedência sobre o handler padrão do Spring MVC.
- **Reteste / Regressão:** Reexecutado em `mvn clean test` (já na stack **Java 25 + Spring Boot 4.2.1**): **28 testes executados, 0 falhas, 0 erros** — incidente **Fechado**.
