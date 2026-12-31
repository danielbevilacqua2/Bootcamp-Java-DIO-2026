# Plano de Execução (`tasks.md`) — API Inteligente de Reconhecimento de Fala (Speech-to-Text)

**Módulo:** `api-reconhecimento-fala` (Projeto 2 do monorepo `Bootcamp Java Itaú 2026`)  
**Stack Alvo:** Java 25 (`release 25`) + **Spring Boot 4.2.1** (starters modularizados)  
**Baseado em:** [requirements.md](requirements.md) e [design.md](design.md)

---

## Tarefas Sequenciais

- [x] **Task 1: Estruturar projeto Maven Java 25 + Spring Boot `4.2.1` (`pom.xml`, `application.yml`, classe principal e Maven Wrapper)**
  - **Arquivos:** `pom.xml`, `src/main/resources/application.yml`, `src/main/java/com/dio/reconhecimentofala/ReconhecimentoFalaApplication.java`, `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`
  - **Requisitos:** `RNF-001`, `RI-001`, `RI-002`, `RI-003`
  - **Critério de conclusão:** `mvn test-compile` compila com Java 25 sem erros e sem dependências fora de escopo (`RI-001`).

- [x] **Task 2: Implementar camada de provedores (`SpeechToTextClient`, `StubSpeechToTextClient` e `GroqSpeechClient`)**
  - **Arquivos:** `src/main/java/com/dio/reconhecimentofala/client/SpeechToTextClient.java`, `StubSpeechToTextClient.java`, `GroqApiProperties.java`, `GroqWhisperResponse.java`, `GroqRestClientConfig.java`, `GroqSpeechClient.java`
  - **Requisitos:** `RF-003`, `RI-002`, `RI-004`
  - **Critério de conclusão:** Código compila sem warnings, valida timeouts `> 0` e ativa `stub` por padrão.

- [x] **Task 3: Implementar `TranscricaoService` com validação de borda e medição de latência**
  - **Arquivos:** `src/main/java/com/dio/reconhecimentofala/service/TranscricaoService.java`, `src/main/java/com/dio/reconhecimentofala/api/TranscricaoResponse.java`
  - **Requisitos:** `RF-001`, `RF-002`
  - **Critério de conclusão:** Todas as regras de borda lançam `IllegalArgumentException` antes de acionar qualquer provedor.

- [x] **Task 4: Implementar `TranscricaoController` e `GlobalExceptionHandler` (RFC 7807)**
  - **Arquivos:** `src/main/java/com/dio/reconhecimentofala/api/TranscricaoController.java`, `GlobalExceptionHandler.java`
  - **Requisitos:** `RF-001`, `RF-004`, `RI-003`
  - **Critério de conclusão:** Controlador fino delega 100% ao service e handler cobre todos os códigos exigidos.

- [x] **Task 5: Criar testes unitários 100% offline (`TranscricaoServiceTest` e `GroqSpeechClientTest`) — Regra 50/50**
  - **Arquivos:** `src/test/java/com/dio/reconhecimentofala/service/TranscricaoServiceTest.java`, `src/test/java/com/dio/reconhecimentofala/client/GroqSpeechClientTest.java`
  - **Requisitos:** `RF-002`, `RF-003`, `RNF-002`, `RI-002`, `RI-004`
  - **Critério de conclusão:** `mvn test -Dtest=TranscricaoServiceTest,GroqSpeechClientTest` passa 100% offline.

- [x] **Task 6: Criar testes de contrato Web com `@WebMvcTest` (Spring Boot 4) + `@MockitoBean` — Regra 50/50**
  - **Arquivos:** `src/test/java/com/dio/reconhecimentofala/api/TranscricaoControllerTest.java`
  - **Requisitos:** `RF-001`, `RF-002`, `RF-004`, `RNF-002`, `RI-003`
  - **Critério de conclusão:** `mvn test -Dtest=TranscricaoControllerTest` passa 100% offline.

- [x] **Task 7: Criar containerização (`Dockerfile`, `.dockerignore`), `.env.example` e documentação (`README.md`)**
  - **Arquivos:** `Dockerfile`, `.dockerignore`, `.env.example`, `README.md` (e atualização do `README.md` raiz do monorepo)
  - **Requisitos:** `RF-005`, `RNF-003`, `RI-002`
  - **Critério de conclusão:** Todos os arquivos de operação e documentação presentes e consistentes com o código.

- [x] **Task 8: Executar regressão completa (`mvn clean test`) e fechamento formal `/qa-sdd`**
  - **Arquivos:** `docs/qa/plano-de-teste.md`, `docs/qa/casos-de-teste.md`, `docs/qa/incidentes.md`, `docs/qa/sumario-testes.md`
  - **Requisitos:** `RNF-002` e rastreabilidade total (`RF-001..005`, `RNF-001..003`, `RI-001..004`)
  - **Critério de conclusão:** `BUILD SUCCESS` e sumário de QA com 100% dos requisitos rastreados.

---

## Verificação Cruzada (100% de Cobertura)

| Requisito | Coberto em `design.md` | Coberto em `tasks.md` |
| :--- | :--- | :--- |
| `RF-001` (`POST /api/transcricao` + `TranscricaoResponse`) | Seções 1, 2, 3.5, 5 | Tasks 3, 4, 6 |
| `RF-002` (Validação de borda + 25MB) | Seções 1, 3.4, 4, 5 | Tasks 1, 3, 5, 6 |
| `RF-003` (`SpeechToTextClient`: `StubSpeechToTextClient` padrão + `GroqSpeechClient` opcional) | Seções 1, 2, 3.1, 3.2, 3.3, 5 | Tasks 2, 5 |
| `RF-004` (`GlobalExceptionHandler` RFC 7807: `400`, `413`, `502`, `504`) | Seções 1, 3.5, 4, 5 | Tasks 4, 6 |
| `RF-005` (`README.md` Mermaid + modo `stub`/`groq` + `curl.exe` + `.env.example`) | Seção 5 | Task 7 |
| `RNF-001` (Java 25 `release 25`, surefire `argLine`, Spring Boot `4.2.1` modular, sem Lombok) | Seção 1 | Task 1 |
| `RNF-002` (Testes 100% offline 50/50 `@WebMvcTest` + `@MockitoBean` + `/qa-sdd`) | Seção 5 | Tasks 5, 6, 8 |
| `RNF-003` (`Dockerfile` multi-stage `eclipse-temurin:25` non-root + `.dockerignore`) | Seção 1 | Task 7 |
| `RI-001` (Escopo estrito: sem resumo, chat LLM, BD ou TTS) | Seções 1, 5 | Tasks 1, 8 |
| `RI-002` (Zero credenciais hardcoded; apenas `${GROQ_API_KEY:}`) | Seções 1, 3.3, 5 | Tasks 1, 2, 5, 7 |
| `RI-003` (Zero vazamento de stack trace / sem HTTP 500 para falhas mapeadas) | Seções 1, 3.5, 4, 5 | Tasks 1, 4, 6 |
| `RI-004` (Timeout obrigatório `connect` e `read` no `RestClient`) | Seções 1, 2, 3.3, 5 | Tasks 2, 5 |
