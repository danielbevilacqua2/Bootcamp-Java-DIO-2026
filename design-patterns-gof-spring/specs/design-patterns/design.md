# Design Técnico — Design Patterns: GoF ao Spring Framework

**Módulo:** `design-patterns-gof-spring`  
**Pacote Base:** `com.dio.designpatterns`  
**Stack:** Java 25 (`release 25`), Maven, **Spring Boot 4.2.1** (starters modularizados), JUnit 5, MockMvc, SLF4J, Docker (*multi-stage* `eclipse-temurin:25`)  
**Referência:** [requirements.md](requirements.md)

---

## 1. Arquitetura do Módulo

O projeto é dividido em três camadas principais com fronteiras bem definidas para evidenciar a evolução dos padrões GoF puros para as abstrações do Spring Framework 7 / Spring Boot 4:

| Pacote | Responsabilidade | Acoplamento Spring | Requisitos |
| :--- | :--- | :--- | :--- |
| `com.dio.designpatterns.gof` | Implementações clássicas GoF (Singleton DCL, Strategy manual, Facade com `Map` manual). | **Zero** (`RI-001`) | `RF-001`, `RI-001` |
| `com.dio.designpatterns.spring` | Evolução idiomática Spring (IoC/DI com `List<NotificacaoStrategy>` -> `Map` imutável, `@Service` Singleton e AOP `@Aspect`). | Spring Core, Context e AspectJ (`spring-boot-starter-aspectj`) | `RF-002`, `RI-002` |
| `com.dio.designpatterns.api` | API REST fina (`POST /api/pedidos`), validação Bean Validation e tratamento RFC 7807 (`ProblemDetail`). | Spring WebMVC + Validation (`spring-boot-starter-webmvc`, `spring-boot-starter-validation`) | `RF-003`, `RI-003` |

### Diagrama de Fluxo (Camada Spring + API REST)

```mermaid
flowchart LR
    Client["Cliente HTTP (POST /api/pedidos)"] --> Controller["PedidoController"]
    Controller --> Proxy["PedidoSpringFacade [Proxy AOP: LogExecucaoAspect]"]
    Proxy --> Map["Map&lt;String, NotificacaoStrategy&gt; (Imutável)"]
    Map -->|EMAIL| Email["EmailSpringStrategy"]
    Map -->|SMS| Sms["SmsSpringStrategy"]
    Map -->|WHATSAPP| WhatsApp["WhatsAppSpringStrategy"]

    Controller -. Bean Validation / IllegalArgument / JSON Malformado .-> Advice["GlobalExceptionHandler (@RestControllerAdvice)"]
    Advice -. HTTP 400 (application/problem+json) .-> Problem["ProblemDetail (RFC 7807)"]
```

### Configuração de Build, Dependências Modularizadas (Spring Boot 4.2.1) e Runtime (`RNF-001` e `RNF-003`)
- `pom.xml`:
  - Parent: `org.springframework.boot:spring-boot-starter-parent:4.2.1`
  - `<java.version>25</java.version>`
  - Starters modularizados do Spring Boot 4:
    - `spring-boot-starter-webmvc` (Web MVC)
    - `spring-boot-starter-validation` (Jakarta Bean Validation)
    - `spring-boot-starter-aspectj` (AOP / `@Aspect` para `LogExecucaoAspect`)
    - `spring-boot-starter-test` (`test`)
    - `spring-boot-starter-webmvc-test` (`test` — fornece `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`)
  - Plugins:
    - `maven-compiler-plugin` com `<release>25</release>`
    - `maven-surefire-plugin` com `<argLine>-XX:+EnableDynamicAgentLoading -Xshare:off</argLine>`
  - Sem Lombok: uso de Java `record` para DTOs/resultados e getters explícitos em classes com estado.
- `Dockerfile`:
  - Estágio 1 (`build`): `eclipse-temurin:25-jdk` utilizando `./mvnw` para build reproduzível.
  - Estágio 2 (`runtime`): `eclipse-temurin:25-jre` executando com usuário *non-root* (`appuser`).

---

## 2. Modelo de Dados e DTOs (Sem Persistência em Banco)

O domínio é *stateless* em memória (processamento e despacho de notificações de pedidos). Todos os modelos de entrada e saída são Java `record` imutáveis:

### `ResultadoPedidoGof` (`com.dio.designpatterns.gof`)
| Campo | Tipo | Obrigatoriedade / Regra |
| :--- | :--- | :--- |
| `canal` | `String` | Normalizado em `UPPERCASE` (`EMAIL`, `SMS`) |
| `destinatario` | `String` | Não nulo, não vazio (`trim`) |
| `item` | `String` | Não nulo, não vazio (`trim`) |
| `ambiente` | `String` | Obtido de `ConfiguracaoGofSingleton.getAmbiente()` |
| `mensagemNotificacao` | `String` | Mensagem formatada retornada pela `NotificacaoGofStrategy` |

### `ResultadoPedidoSpring` (`com.dio.designpatterns.spring`)
| Campo | Tipo | Obrigatoriedade / Regra |
| :--- | :--- | :--- |
| `canal` | `String` | Normalizado em `UPPERCASE` (`EMAIL`, `SMS`, `WHATSAPP`) |
| `destinatario` | `String` | Não nulo, não vazio (`trim`) |
| `item` | `String` | Não nulo, não vazio (`trim`) |
| `ambiente` | `String` | Injetado via `@Value("${app.ambiente:PRODUCAO}")` |
| `mensagemNotificacao` | `String` | Mensagem formatada retornada pela `NotificacaoStrategy` |
| `processadoEm` | `Instant` | Timestamp UTC de conclusão (`Instant.now()`) |

### `PedidoRequest` (`com.dio.designpatterns.api`)
| Campo | Tipo | Constraint (Jakarta Validation) |
| :--- | :--- | :--- |
| `canal` | `String` | `@NotBlank(message = "O campo 'canal' e obrigatorio.")` |
| `destinatario` | `String` | `@NotBlank(message = "O campo 'destinatario' e obrigatorio.")` |
| `item` | `String` | `@NotBlank(message = "O campo 'item' e obrigatorio.")` |

### `PedidoResponse` (`com.dio.designpatterns.api`)
Espelha `ResultadoPedidoSpring` com método fábrica estático `PedidoResponse.de(ResultadoPedidoSpring)` mantendo a camada `spring/` desacoplada da camada `api/`.

---

## 3. Contratos e Interfaces

### 3.1 Camada GoF (`com.dio.designpatterns.gof`)
```java
public final class ConfiguracaoGofSingleton {
    private static volatile ConfiguracaoGofSingleton instancia;
    public static ConfiguracaoGofSingleton getInstancia();
    public String getAmbiente();
    public String getPrefixoNotificacao();
}

public interface NotificacaoGofStrategy {
    String enviar(String destinatario, String mensagem);
}

public class PedidoGofFacade {
    public ResultadoPedidoGof processarPedido(String canal, String destinatario, String item);
}
```

### 3.2 Camada Spring (`com.dio.designpatterns.spring`)
```java
public interface NotificacaoStrategy {
    String canal();
    String enviar(String destinatario, String mensagem);
}

@Service
public class PedidoSpringFacade {
    public PedidoSpringFacade(
        List<NotificacaoStrategy> estrategiasDisponiveis,
        @Value("${app.ambiente:PRODUCAO}") String ambiente
    );
    public ResultadoPedidoSpring processarPedido(String canal, String destinatario, String item);
    public Set<String> canaisDisponiveis();
}

@Aspect
@Component
public class LogExecucaoAspect {
    @Around("execution(* com.dio.designpatterns.spring.PedidoSpringFacade.*(..))")
    public Object registrarTempoExecucao(ProceedingJoinPoint joinPoint) throws Throwable;
}
```

### 3.3 Contrato HTTP REST (`com.dio.designpatterns.api`)

- **Endpoint:** `POST /api/pedidos`
- **Content-Type:** `application/json`
- **Request Body:**
```json
{
  "canal": "WHATSAPP",
  "destinatario": "+5511999998888",
  "item": "Notebook Java 25"
}
```
- **Respostas:**
  - `200 OK` (`application/json`): retorna `PedidoResponse` com `canal`, `destinatario`, `item`, `ambiente`, `mensagemNotificacao` e `processadoEm`.
  - `400 Bad Request` (`application/problem+json` — RFC 7807 `ProblemDetail`):
    - **Erro de validação Bean Validation** (`MethodArgumentNotValidException`): `title: "Erro de validacao"`, `status: 400`, propriedade `erros` mapeando `campo -> mensagem`.
    - **Canal inválido / regra de negócio** (`IllegalArgumentException`): `title: "Requisicao invalida"`, `status: 400`, `detail` contendo o motivo e os canais suportados.
    - **JSON malformado** (`HttpMessageNotReadableException`): `title: "Payload malformado"`, `status: 400`, `detail: "Payload JSON invalido ou malformado."`.
  - `500 Internal Server Error` (`application/problem+json`): fallback genérico apenas para falhas imprevistas, nunca expondo stack trace (`server.error.include-stacktrace: never`).

---

## 4. Fluxo de Dados e Tratamento de Erros

1. `PedidoController` recebe `@Valid @RequestBody PedidoRequest`.
   - JSON malformado → `HttpMessageNotReadableException` → `GlobalExceptionHandler` retorna HTTP `400` (`ProblemDetail`).
   - Campo nulo/vazio → `MethodArgumentNotValidException` → `GlobalExceptionHandler` retorna HTTP `400` (`ProblemDetail` com mapa `erros`).
2. `PedidoController` delega integralmente para `PedidoSpringFacade.processarPedido(...)`.
3. O proxy AOP (`LogExecucaoAspect`, ativado por `spring-boot-starter-aspectj`) intercepta a chamada, mede `System.nanoTime()`, executa `joinPoint.proceed()` e, no bloco `finally`, grava em SLF4J:
   `evento=execucao_facade metodo=... status=SUCESSO|ERRO duracaoMs=...`
4. `PedidoSpringFacade` normaliza `canal` para maiúsculas e busca no `Map<String, NotificacaoStrategy>` imutável via `Optional.ofNullable(estrategias.get(canalValidado)).orElseThrow(...)` — **zero `if/else` ou `switch`** (`RI-002`).
5. Em caso de canal inexistente → lança `IllegalArgumentException` → `LogExecucaoAspect` registra `status=ERRO` → `GlobalExceptionHandler` (`@Order(Ordered.HIGHEST_PRECEDENCE)`) converte em HTTP `400` `ProblemDetail` sem stack trace (`RI-003`).

---

## 5. Estratégia de Testabilidade e Qualidade (Regra 50/50 — Modelo V)

O design garante desacoplamento em todos os níveis:
- **Testes Unitários Puros (`GofPatternsTest`):** sem contexto Spring; validam unicidade (`assertSame`) e concorrência do Singleton, estratégias `EMAIL`/`SMS`, validações de entrada e auditoria arquitetural (`RI-001` — nenhum arquivo em `gof/` contém `org.springframework`).
- **Testes de Integração Spring + AOP (`PedidoSpringFacadeTest`):** validam escopo Singleton do bean, encapsulamento por Proxy AOP (`AopUtils.isAopProxy`), despacho de `EMAIL`, `SMS` e `WHATSAPP`, captura real de log estruturado (`OutputCaptureExtension`) para sucesso e erro, campos em branco e auditoria estática de ausência de `if/else`/`switch` (`RI-002`).
- **Testes de Contrato HTTP (`PedidoControllerTest` com `MockMvc`):** utilizam `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc` (Spring Boot 4) para validar `200 OK` e `400 Bad Request` (`application/problem+json`, sem campo `trace`) para canal inexistente, campos vazios, campos nulos e JSON malformado.

### Matriz de Rastreabilidade (`Requisito -> Casos de Teste`)

| Requisito | Fluxo Positivo (50%) | Fluxo Negativo / Inverso (50%) | Classe de Teste |
| :--- | :--- | :--- | :--- |
| `RF-001` | CT-01 (`assertSame` Singleton), CT-02 (concorrência), CT-03 (`EMAIL`), CT-04 (`SMS`) | CT-05 (canal inexistente), CT-06 (campos nulos/vazios) | `GofPatternsTest` |
| `RI-001` | — | CT-07 (auditoria de ausência de imports `org.springframework` em `gof/`) | `GofPatternsTest` |
| `RF-002` | CT-08 (Singleton Spring + `isAopProxy`), CT-09 (`EMAIL`/`SMS`/`WHATSAPP` + log AOP `SUCESSO`) | CT-10 (canal inexistente + log AOP `ERRO`), CT-11 (campos nulos/vazios na Facade) | `PedidoSpringFacadeTest` |
| `RI-002` | — | CT-12 (auditoria estática: zero `if/else`/`switch` em `PedidoSpringFacade`) | `PedidoSpringFacadeTest` |
| `RF-003` | CT-13 (`POST /api/pedidos` 200 OK para `EMAIL`, `SMS`, `WHATSAPP`) | CT-14 (400 canal inexistente), CT-15 (400 campos vazios), CT-16 (400 campos nulos) | `PedidoControllerTest` |
| `RI-003` | — | CT-17 (400 JSON malformado, nunca 500, `$.trace` ausente em todos os erros) | `PedidoControllerTest` |
| `RF-004`, `RNF-001..003` | Build Maven Java 25 (`release 25`, surefire `argLine`) + Spring Boot 4.2.1, `Dockerfile` multi-stage non-root, `README.md` com Mermaid + ADR | Verificação de falha limpa e relatório `/qa-sdd` | Verificação Maven + `/qa-sdd` |
