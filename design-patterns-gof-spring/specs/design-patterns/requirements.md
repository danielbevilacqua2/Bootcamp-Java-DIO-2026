# Especificação de Requisitos — Design Patterns: GoF ao Spring Framework

## 1. Visão Geral e Objetivo
Demonstrar, em um único projeto Maven (**Java 25 + Spring Boot 4.2.1**), a evolução prática dos padrões de projeto clássicos do catálogo **GoF** (Java puro) para as abstrações idiomáticas do **Spring Framework** (IoC/DI e AOP), utilizando o domínio de **Processamento e Notificação de Pedidos**.

---

## 2. Requisitos Funcionais (RF)

### RF-001 — Camada GoF (Java Puro, sem anotações Spring)
Implementar no pacote `com.dio.designpatterns.gof` (zero acoplamento com Spring):
- **Singleton (`ConfiguracaoGofSingleton`):** *thread-safe* com *Double-Checked Locking* (`volatile` + `synchronized`) armazenando a configuração de ambiente.
- **Strategy (`NotificacaoGofStrategy`):** implementações `EmailGofStrategy` e `SmsGofStrategy` instanciadas manualmente.
- **Facade (`PedidoGofFacade`):** orquestra o Singleton e um `Map<String, NotificacaoGofStrategy>` montado manualmente, validando entradas e lançando `IllegalArgumentException` para canal inexistente ou campos em branco.

### RF-002 — Camada Spring (IoC/DI + Open/Closed)
Implementar no pacote `com.dio.designpatterns.spring`:
- **Strategy (`NotificacaoStrategy`):** contrato com `String canal()` e implementações `@Component` (`EmailSpringStrategy`, `SmsSpringStrategy`, `WhatsAppSpringStrategy`).
- **Facade + Singleton gerenciado (`PedidoSpringFacade`):** anotada com `@Service`, recebendo `List<NotificacaoStrategy>` no construtor e convertendo em `Map<String, NotificacaoStrategy>` imutável (permitindo adicionar novos canais sem alterar `if/else`).
- **Proxy / Decorator via Spring AOP (`LogExecucaoAspect`):** intercepta a execução de `PedidoSpringFacade` usando `spring-boot-starter-aspectj` para registrar tempo de execução em log estruturado (SLF4J) sem poluir a regra de negócio.

### RF-003 — API REST Fina e Tratamento Padronizado de Erros
- Expor `POST /api/pedidos` em `PedidoController` aceitando payload JSON (Java `record` com Bean Validation: `canal`, `destinatario` e `item` obrigatórios) e delegando integralmente para `PedidoSpringFacade`.
- Tratar erros de validação e canal inválido (`IllegalArgumentException`) via `@RestControllerAdvice` retornando `ProblemDetail` (RFC 7807) com HTTP `400 Bad Request`.

### RF-004 — Documentação Técnica e ADR (`README.md`)
Incluir visão geral, diagrama de arquitetura em **Mermaid** (`PedidoController -> PedidoSpringFacade [Proxy AOP] -> Map<String, NotificacaoStrategy>`), tabela comparativa **GoF vs. Spring**, **ADR** explicando quando usar GoF puro vs. Spring, e comandos de execução (`mvn test`, Docker e `curl`).

---

## 3. Requisitos Não Funcionais (RNF)
- **RNF-001 (Stack e Build):** Java 25 (`<java.version>25</java.version>`, `maven-compiler-plugin` com `<release>25</release>` e `maven-surefire-plugin` com `-XX:+EnableDynamicAgentLoading -Xshare:off`), Maven, **Spring Boot `4.2.1`** com starters modularizados (`spring-boot-starter-webmvc`, `spring-boot-starter-validation`, `spring-boot-starter-aspectj`, `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`), sem Lombok (usar `record` e getters explícitos).
- **RNF-002 (Qualidade e Testes 50/50):** JUnit 5 + MockMvc cobrindo unicidade do Singleton (`assertSame`), todas as estratégias (`EMAIL`, `SMS`, `WHATSAPP`), interceptação do Aspect AOP, HTTP 200 e cenários inválidos (HTTP 400 para canal inexistente ou campos vazios/nulos), com fechamento formal `/qa-sdd`.
- **RNF-003 (Containerização):** `Dockerfile` *multi-stage* com `eclipse-temurin:25-jdk` (build) e `eclipse-temurin:25-jre` (runtime *non-root*), além de `.dockerignore` e `.gitignore`.

---

## 4. Requisitos Inversos (RI)
- **RI-001:** Nenhuma classe em `gof/` pode importar pacotes `org.springframework.*`.
- **RI-002:** Proibido usar `if/else` ou `switch` na `PedidoSpringFacade` para escolher a estratégia de notificação.
- **RI-003:** Proibido expor stack trace ao cliente na API REST ou retornar HTTP 500 para canal inválido / payload malformado.
