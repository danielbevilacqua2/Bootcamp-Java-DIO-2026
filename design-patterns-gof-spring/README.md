# Design Patterns: GoF ao Spring Framework

Projeto Maven em **Java 25 + Spring Boot 4.2.1** que demonstra, no domínio de **Processamento e Notificação de Pedidos**, a evolução prática dos padrões de projeto clássicos do catálogo **Gang of Four (GoF)** em Java puro para as abstrações idiomáticas do **Spring Framework** (**IoC/DI** e **AOP**).

---

## 1. Visão Geral

O projeto organiza dois mundos lado a lado no mesmo repositório:

- **`com.dio.designpatterns.gof`** — Implementação 100% Java puro (zero imports de `org.springframework.*`), com:
  - `ConfiguracaoGofSingleton`: *Singleton* *thread-safe* com *Double-Checked Locking* (`volatile` + `synchronized`).
  - `NotificacaoGofStrategy`, `EmailGofStrategy`, `SmsGofStrategy`: *Strategy* instanciado manualmente.
  - `PedidoGofFacade`: *Facade* que orquestra o Singleton e um `Map<String, NotificacaoGofStrategy>` montado manualmente.
- **`com.dio.designpatterns.spring`** — Evolução idiomática com Spring Framework:
  - `NotificacaoStrategy` + `@Component` (`EmailSpringStrategy`, `SmsSpringStrategy`, `WhatsAppSpringStrategy`): *Strategy* com descoberta automática pelo container.
  - `PedidoSpringFacade` (`@Service`): *Facade* + *Singleton* gerenciado pelo Spring, recebendo `List<NotificacaoStrategy>` no construtor e indexando em um `Map<String, NotificacaoStrategy>` imutável (**Open/Closed Principle**, sem `if/else` ou `switch`).
  - `LogExecucaoAspect` (`@Aspect` + `@Component`): *Proxy / Decorator* via Spring AOP registrando tempo de execução em log estruturado (SLF4J) sem poluir a regra de negócio.
- **`com.dio.designpatterns.api`** — API REST fina (`POST /api/pedidos`) com Java `record`, Bean Validation e tratamento centralizado de erros em `GlobalExceptionHandler` retornando `ProblemDetail` (**RFC 7807**).

---

## 2. Diagrama de Arquitetura

```mermaid
flowchart LR
    Client["Cliente HTTP (POST /api/pedidos)"] --> Controller["PedidoController (REST Fino)"]
    Controller --> Proxy["PedidoSpringFacade [Proxy AOP: LogExecucaoAspect]"]
    Proxy --> Map["Map&lt;String, NotificacaoStrategy&gt; (Imutável)"]
    Map -->|EMAIL| Email["EmailSpringStrategy"]
    Map -->|SMS| Sms["SmsSpringStrategy"]
    Map -->|WHATSAPP| WhatsApp["WhatsAppSpringStrategy"]

    Controller -. Erro Validação / Canal Inválido / JSON Malformado .-> Advice["GlobalExceptionHandler (@RestControllerAdvice)"]
    Advice -. HTTP 400 .-> Problem["ProblemDetail (RFC 7807)"]
```

---

## 3. Tabela Comparativa — GoF Puro vs. Spring Framework

| Padrão GoF | Implementação GoF Pura (`gof/`) | Evolução no Spring (`spring/`) | Ganho Arquitetural |
| :--- | :--- | :--- | :--- |
| **Singleton** | `ConfiguracaoGofSingleton` com `volatile` + `synchronized` (*Double-Checked Locking*) e construtor privado. | Escopo padrão de beans (`@Service`, `@Component`) gerenciado pelo container IoC. | Elimina boilerplate de sincronização manual e facilita testes unitários (sem estado global rígido). |
| **Strategy** | `EmailGofStrategy` e `SmsGofStrategy` instanciados com `new` dentro do mapa da Facade. | Beans `@Component` implementando `NotificacaoStrategy` injetados automaticamente via `List<NotificacaoStrategy>`. | Aderência estrita ao **Open/Closed Principle**: adicionar `WhatsAppSpringStrategy` não exige alterar `PedidoSpringFacade`. |
| **Facade** | `PedidoGofFacade` acoplada ao `getInstancia()` e ao registro manual de estratégias. | `PedidoSpringFacade` (`@Service`) com injeção por construtor e `Map` imutável. | Baixo acoplamento, imutabilidade de dependências e fácil substituição por dublês em testes. |
| **Proxy / Decorator** | Exigiria criar wrappers manuais replicando toda a assinatura da Facade. | `LogExecucaoAspect` com `@Around` via `spring-boot-starter-aspectj`. | Separação limpa de interesses transversais (observabilidade/métricas) sem poluir regras de negócio. |

---

## 4. ADR — Quando Usar GoF Puro vs. Spring Framework

### ADR-001: Escolha entre Padrões GoF Puros e Abstrações do Spring Framework

- **Status:** Aceito
- **Contexto:** Ao desenvolver aplicações corporativas em Java, padrões GoF clássicos resolvem problemas recorrentes de design orientado a objetos, mas frequentemente introduzem código repetitivo (*boilerplate*) e acoplamento à instanciação (`new`, `getInstancia()`). O Spring Framework oferece mecanismos nativos de IoC/DI e AOP que absorvem grande parte dessa infraestrutura.
- **Decisão:**
  - **Usar GoF puro (Java sem framework)** quando:
    - O código pertence a uma biblioteca/SDK de domínio puro que não deve depender de frameworks externos.
    - Há restrições severas de *cold start*, footprint de memória ou execução em ambientes sem container IoC (ex.: CLIs leves, funções *serverless* minimalistas).
    - O padrão modela comportamento puramente algorítmico ou estrutural local (ex.: *State*, *Builder*, *Composite* em estruturas de dados internas).
  - **Usar abstrações idiomáticas do Spring (IoC/DI + AOP)** quando:
    - A aplicação já executa sobre Spring Boot (APIs REST, microsserviços, workers).
    - É necessário gerenciar ciclo de vida de componentes (*Singleton* por contexto), extensibilidade aberta (*Strategy* via injeção de coleções) e preocupações transversais (*Proxy/Decorator* via AOP para logging, transações, métricas e segurança).
- **Consequências:**
  - Redução de código repetitivo e eliminação de condicionais (`if/else`/`switch`) para despacho de estratégias.
  - Melhor testabilidade via injeção por construtor e validação de contrato HTTP com MockMvc.
  - Trade-off: dependência do container Spring na camada de aplicação, mitigada mantendo regras críticas desacopladas quando necessário.

---

## 5. Como Executar

### Pré-requisitos
- **Java 25** (Eclipse Temurin 25 ou compatível)
- **Maven 3.9+** (ou Maven Wrapper `./mvnw`)
- **Docker** (opcional, para execução em container)

### Executar a suíte de testes (`mvn test`)
```bash
mvn test
```

### Executar a aplicação localmente
```bash
mvn spring-boot:run
```

### Executar com Docker (multi-stage, runtime *non-root*)
```bash
docker build -t design-patterns-gof-spring:1.0.0 .
docker run --rm -p 8080:8080 design-patterns-gof-spring:1.0.0
```

### Testar a API com `curl`

**1. Processar pedido via `WHATSAPP` (HTTP 200 OK):**
```bash
curl -i -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -d '{"canal":"WHATSAPP","destinatario":"+5511999998888","item":"Notebook Java 25"}'
```

**2. Processar pedido via `EMAIL` (HTTP 200 OK):**
```bash
curl -i -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -d '{"canal":"EMAIL","destinatario":"dev@dio.com","item":"Livro Design Patterns"}'
```

**3. Canal inexistente (HTTP 400 Bad Request — RFC 7807 `ProblemDetail`):**
```bash
curl -i -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -d '{"canal":"TELEGRAM","destinatario":"@dev","item":"Mouse"}'
```

**4. Campos em branco (HTTP 400 Bad Request — Bean Validation):**
```bash
curl -i -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -d '{"canal":"","destinatario":"","item":""}'
```
