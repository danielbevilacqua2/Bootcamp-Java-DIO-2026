# Matriz de Rastreabilidade e Casos de Teste

**Plano Vinculado:** `PT-DESIGN-PATTERNS-v1.0`  
**Regra 50/50:** 100% dos requisitos (`RF-001..004`, `RNF-001..003`, `RI-001..003`) cobertos por cenários positivos (caminho feliz/alternativo) e negativos (exceções, limites e requisitos inversos).

---

## 1. Matriz de Rastreabilidade

| ID Requisito | Descrição Resumida | Fluxo / Camada | Casos de Teste Vinculados |
| :--- | :--- | :--- | :--- |
| `RF-001` | Singleton DCL, Strategy manual e Facade GoF | `gof/` (Unitário) | `CT-001`, `CT-002`, `CT-003`, `CT-004`, `CT-005`, `CT-006` |
| `RI-001` *(Inverso)* | Zero imports `org.springframework.*` em `gof/` | `gof/` (Arquitetura) | `CT-007` |
| `RF-002` | Strategy Spring, Facade `@Service` com `Map` imutável e AOP `LogExecucaoAspect` | `spring/` (Integração) | `CT-008`, `CT-009`, `CT-010`, `CT-011` |
| `RI-002` *(Inverso)* | Proibido `if/else` ou `switch` em `PedidoSpringFacade` | `spring/` (Arquitetura) | `CT-012` |
| `RF-003` | `POST /api/pedidos` fino + Bean Validation + `ProblemDetail` RFC 7807 | `api/` (MockMvc) | `CT-013`, `CT-014`, `CT-015`, `CT-016` |
| `RI-003` *(Inverso)* | Proibido expor stack trace ou HTTP 500 para entrada inválida/malformada | `api/` (MockMvc) | `CT-014`, `CT-015`, `CT-016`, `CT-017` |
| `RF-004` | `README.md` com Mermaid, tabela comparativa GoF vs. Spring, ADR e comandos | Documentação | `CT-018` |
| `RNF-001` | Java 25 (`release 25`), Surefire `argLine`, Spring Boot `4.2.1` modular, sem Lombok | Build Maven | `CT-019` |
| `RNF-002` | Suíte 50/50 JUnit 5 + MockMvc + AOP + `/qa-sdd` | Regressão | `CT-001` a `CT-017`, `CT-019` |
| `RNF-003` | `Dockerfile` multi-stage `eclipse-temurin:25` non-root + `.dockerignore` + `.gitignore` | Containerização | `CT-020` |

---

## 2. Tabela de Casos de Teste

| ID | Requisito / Cenário | Tipo (50/50) | Pré-condições | Dados de Entrada | Procedimento (Passos) | Resultado Esperado | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `CT-001` | `RF-001` — Unicidade Singleton GoF | Positivo | Nenhuma | 2 chamadas a `getInstancia()` | Chamar `ConfiguracaoGofSingleton.getInstancia()` duas vezes | `assertSame(inst1, inst2)` e `ambiente == "PRODUCAO"` | **Aprovado** |
| `CT-002` | `RF-001` — Thread-safety Singleton GoF | Positivo | Pool de 16 threads | Acesso simultâneo via `CountDownLatch` | Disparar 16 threads chamando `getInstancia()` | Todas retornam exatamente a mesma instância (`assertSame`) | **Aprovado** |
| `CT-003` | `RF-001` — Facade GoF canal `EMAIL` | Positivo | `new PedidoGofFacade()` | `canal="EMAIL"`, `destinatario="cliente@dio.com"`, `item="Notebook Java 25"` | Chamar `processarPedido(...)` | Retorna `ResultadoPedidoGof` com mensagem de e-mail formatada | **Aprovado** |
| `CT-004` | `RF-001` — Facade GoF canal `SMS` (case-insensitive) | Positivo | `new PedidoGofFacade()` | `canal="sms"`, `destinatario="+5511999990000"`, `item="Teclado Mecanico"` | Chamar `processarPedido(...)` | Normaliza para `SMS` e retorna notificação SMS | **Aprovado** |
| `CT-005` | `RF-001` — Facade GoF canal inexistente | Negativo | `new PedidoGofFacade()` | `canal="WHATSAPP"`, `destinatario="+5511999990000"`, `item="Monitor 4K"` | Chamar `processarPedido(...)` | Lança `IllegalArgumentException` citando `WHATSAPP` | **Aprovado** |
| `CT-006` | `RF-001` — Facade GoF campos nulos/vazios/espaços | Negativo | `new PedidoGofFacade()` | `null`, `""`, `"   "`, `"\t\n"` em cada campo | Chamar `processarPedido(...)` para cada combinação inválida | Lança `IllegalArgumentException` em todos os 4 valores-limite | **Aprovado** |
| `CT-007` | `RI-001` — Isolamento de `gof/` | Inverso | Arquivos `.java` em `src/main/java/.../gof` | Conteúdo textual dos fontes | Ler todos os `.java` de `gof/` e buscar `org.springframework` | 0 ocorrências de `org.springframework` | **Aprovado** |
| `CT-008` | `RF-002` — Singleton Spring + Proxy AOP | Positivo | Contexto Spring Boot 4.2.1 | Bean `PedidoSpringFacade` | Comparar beans do `ApplicationContext` e testar `AopUtils.isAopProxy` | `assertSame` verdadeiro e `isAopProxy == true` | **Aprovado** |
| `CT-009` | `RF-002` — Estratégias `EMAIL`, `SMS`, `WHATSAPP` + log AOP | Positivo | Contexto Spring + `OutputCaptureExtension` | `EMAIL`, `SMS`, `WHATSAPP`, `whatsapp` | Invocar `processarPedido(...)` para os 4 casos | Retorno correto e log SLF4J contendo `evento=execucao_facade`, `status=SUCESSO`, `duracaoMs=` | **Aprovado** |
| `CT-010` | `RF-002` — Canal inexistente na Facade Spring + log AOP erro | Negativo | Contexto Spring + `OutputCaptureExtension` | `canal="TELEGRAM"` | Invocar `processarPedido(...)` | Lança `IllegalArgumentException` e AOP registra `status=ERRO` | **Aprovado** |
| `CT-011` | `RF-002` — Campos nulos/vazios na Facade Spring | Negativo | Contexto Spring | `null`, `""`, `"   "`, `"\t\n"` em `canal`, `destinatario` e `item` | Invocar `processarPedido(...)` | Lança `IllegalArgumentException` em todos os cenários | **Aprovado** |
| `CT-012` | `RI-002` — Zero `if/else` ou `switch` na Facade Spring | Inverso | `PedidoSpringFacade.java` | Código-fonte sem comentários | Aplicar regex `\b(if\|else\|switch)\b` | 0 ocorrências encontradas | **Aprovado** |
| `CT-013` | `RF-003` — `POST /api/pedidos` HTTP `200 OK` | Positivo | `MockMvc` configurado | Payloads válidos para `EMAIL`, `SMS`, `WHATSAPP` | Enviar `POST /api/pedidos` | Status `200`, JSON com `canal`, `destinatario`, `item`, `ambiente`, `mensagemNotificacao`, `processadoEm` | **Aprovado** |
| `CT-014` | `RF-003` / `RI-003` — Canal inexistente via REST | Negativo | `MockMvc` configurado | `canal="POMBO_CORREIO"` | Enviar `POST /api/pedidos` | Status `400`, `application/problem+json`, `title="Requisicao invalida"`, sem `$.trace` | **Aprovado** |
| `CT-015` | `RF-003` / `RI-003` — Campos vazios via REST | Negativo | `MockMvc` configurado | `canal=""`, `destinatario="   "`, `item=""` | Enviar `POST /api/pedidos` | Status `400`, `application/problem+json`, `title="Erro de validacao"`, `$.erros` preenchido, sem `$.trace` | **Aprovado** |
| `CT-016` | `RF-003` / `RI-003` — Campos nulos/ausentes via REST | Negativo | `MockMvc` configurado | `{}` | Enviar `POST /api/pedidos` | Status `400`, `application/problem+json`, `title="Erro de validacao"`, `$.erros` preenchido, sem `$.trace` | **Aprovado** |
| `CT-017` | `RI-003` — JSON malformado via REST | Inverso | `MockMvc` configurado | `{ "canal": "EMAIL", ` | Enviar `POST /api/pedidos` | Status `400` (nunca `500`), `title="Payload malformado"`, sem `$.trace` | **Aprovado** |
| `CT-018` | `RF-004` — Documentação `README.md` | Positivo | `README.md` gerado | Inspeção estática | Verificar diagrama Mermaid, tabela GoF vs. Spring, ADR e comandos (`mvn test`, Docker, `curl`) | Todos os itens presentes e atualizados para Spring Boot 4.2.1 | **Aprovado** |
| `CT-019` | `RNF-001` / `RNF-002` — Build Maven Java 25 + Boot 4.2.1 | Positivo | JDK 25 + Maven | `mvn clean test` | Executar `mvn clean test` | `BUILD SUCCESS`, `release 25`, 28 testes passando, 0 falhas, sem warnings de agente/CDS | **Aprovado** |
| `CT-020` | `RNF-003` — Containerização e ignores | Positivo | `Dockerfile`, `.dockerignore`, `.gitignore` | Inspeção estática | Validar multi-stage `eclipse-temurin:25-jdk` -> `eclipse-temurin:25-jre` e `USER appuser` | Multi-stage non-root e arquivos de ignore conformes | **Aprovado** |
