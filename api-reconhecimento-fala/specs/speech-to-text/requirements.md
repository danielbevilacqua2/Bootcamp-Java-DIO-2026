# Especificação de Requisitos — API Inteligente de Reconhecimento de Fala (Speech-to-Text)

## 1. Visão Geral e Escopo (MVP Estrito)
Construir uma API REST em **Java 25 + Spring Boot 4.2.1** (`api-reconhecimento-fala`) focada exclusivamente na transcrição de **Áudio → Texto (Speech-to-Text)**, executável **100% localmente sem chave de API** (modo `stub` padrão) e com integração opcional à API da Groq (`whisper-large-v3-turbo`) via `RestClient` nativo, validação rigorosa de borda e tratamento de erros RFC 7807.

- **Incluído:** Upload `multipart/form-data`, validação de arquivo de áudio, interface `SpeechToTextClient` com seleção de provedor via `@ConditionalOnProperty(name = "speech.provider", ...)` (`StubSpeechToTextClient` padrão e `GroqSpeechClient` opcional com timeout via `RestClient`), resposta estruturada com latência, `ProblemDetail` (RFC 7807), testes 100% offline (50/50), `Dockerfile` *non-root*, `.env.example` e `README.md`.
- **Fora de Escopo (Proibido neste MVP):** Resumo de texto, extração de tarefas, banco de dados, chamadas a LLMs de chat ou Text-to-Speech (TTS).

---

## 2. Requisitos Funcionais (RF)

### RF-001 — Endpoint de Transcrição (`POST /api/transcricao`)
- Receber `multipart/form-data` com campo obrigatório `@RequestParam("audio") MultipartFile audio` e parâmetro opcional `idioma` (padrão `"pt"`).
- Retornar HTTP `200 OK` com JSON mapeado em Java `record`:
  `TranscricaoResponse(String texto, String modelo, String idioma, long tempoProcessamentoMs)`.

### RF-002 — Validação de Borda do Arquivo de Áudio
Na camada `TranscricaoService`, antes de acionar qualquer provedor de transcrição:
- Rejeitar arquivo nulo ou de **0 bytes** (`audio.isEmpty()`).
- Validar extensão permitida (*case-insensitive*): `mp3`, `wav`, `ogg`, `m4a`, `webm`.
- Rejeitar extensões inválidas (ex.: `.txt`, `.pdf`) e arquivos sem nome/extensão, lançando exceção de validação (`IllegalArgumentException`).
- Respeitar o teto do tier gratuito da Groq (`25MB`) via `spring.servlet.multipart.max-file-size` e `max-request-size`.

### RF-003 — Provedor Desacoplado (`SpeechToTextClient`: `stub` padrão + `groq` opcional)
- Definir interface `SpeechToTextClient` (Dependency Inversion Principle) isolando o provedor de transcrição.
- Selecionar a implementação ativa via `@ConditionalOnProperty(name = "speech.provider", ...)`:
  1. **`StubSpeechToTextClient`** (`havingValue = "stub"`, `matchIfMissing = true`): provedor padrão que permite subir a aplicação e testar uploads localmente sem nenhuma chave externa.
  2. **`GroqSpeechClient`** (`havingValue = "groq"`): integração real utilizando **`RestClient`** nativo com **timeouts configurados** (*connect* e *read* timeout via `ClientHttpRequestFactory`), enviando `POST` `MediaType.MULTIPART_FORM_DATA` para `${groq.api.url}` (`https://api.groq.com/openai/v1/audio/transcriptions`) com header `Authorization: Bearer ${groq.api.key}` e corpo `MultiValueMap<String, Object>`:
     - `file`: `ByteArrayResource` sobrescrevendo `getFilename()` com o nome original do arquivo.
     - `model`: `${groq.api.model:whisper-large-v3-turbo}`.
     - `language`: idioma recebido (padrão `"pt"`).
     - Mapear resposta JSON da Groq no record `GroqWhisperResponse(String text)`.

### RF-004 — Tratamento Global de Erros (RFC 7807 `ProblemDetail`)
Em `GlobalExceptionHandler` (`@RestControllerAdvice` com `@Order(Ordered.HIGHEST_PRECEDENCE)`):
- `IllegalArgumentException` / `MissingServletRequestPartException` → **HTTP 400 Bad Request**
- `MaxUploadSizeExceededException` → **HTTP 413 Content Too Large**
- Timeout de leitura/conexão externo (`ResourceAccessException` com causa de timeout) → **HTTP 504 Gateway Timeout**
- Demais falhas de comunicação com a API externa (`RestClientException`) → **HTTP 502 Bad Gateway**

### RF-005 — Documentação (`README.md`) e `.env.example`
- Diagrama **Mermaid** (`Cliente -> TranscricaoController -> TranscricaoService -> SpeechToTextClient -> [StubSpeechToTextClient | GroqSpeechClient -> Groq Whisper API]`).
- Instruções de execução **sem chave** (modo `stub` padrão) e modo opcional com Groq (incluindo passo a passo para gerar `GROQ_API_KEY` em `https://console.groq.com`).
- Exemplos prontos de teste via **`curl.exe` no Windows PowerShell**, Docker e `mvn clean test`.
- Arquivo `.env.example` documentando `SPEECH_PROVIDER=stub` e `GROQ_API_KEY=sua_chave_aqui`.

---

## 3. Requisitos Não Funcionais (RNF)
- **RNF-001 (Stack):** Java 25 (`<java.version>25</java.version>`, `maven-compiler-plugin` `release 25`, `maven-surefire-plugin` `-XX:+EnableDynamicAgentLoading -Xshare:off`), Maven, **Spring Boot `4.2.1`** (`spring-boot-starter-webmvc`, `spring-boot-starter-validation`, `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`), sem Lombok.
- **RNF-002 (Testes 100% Offline 50/50):** JUnit 5 + MockMvc (`@WebMvcTest` do Spring Boot 4 + `@MockitoBean`) + testes unitários do `TranscricaoService`, `StubSpeechToTextClient`, `GroqSpeechClient` e ativação condicional (`stub` vs. `groq`), cobrindo caminho feliz (`.mp3`/`.wav`), arquivo vazio (0 bytes), extensão inválida (`.txt`), arquivo ausente, limite excedido (`413`), falha externa (`502`) e timeout (`504`), com fechamento formal `/qa-sdd`.
- **RNF-003 (Containerização):** `Dockerfile` *multi-stage* `eclipse-temurin:25-jdk` → `eclipse-temurin:25-jre` *non-root* + `.dockerignore`.

---

## 4. Requisitos Inversos (RI)
- **RI-001 (Escopo Estrito):** Nenhuma funcionalidade de resumo, LLM de chat, banco de dados ou TTS.
- **RI-002 (Segurança de Credenciais):** Nunca hardcodear chaves reais da Groq no código, testes ou Git; ler exclusivamente de variável de ambiente (`${GROQ_API_KEY:}`).
- **RI-003 (Zero Vazamento de Stack Trace):** Nenhuma resposta de erro REST pode expor stack trace (`trace`) ou retornar HTTP 500 para entrada inválida/falha mapeada do provedor externo.
- **RI-004 (Timeout Obrigatório):** O `RestClient` nunca pode operar sem *connect* e *read* timeout configurados.
