# Design Técnico — API Inteligente de Reconhecimento de Fala (Speech-to-Text)

**Módulo:** `api-reconhecimento-fala` (Projeto 2 do monorepo `Bootcamp Java Itaú 2026`)  
**Pacote Base:** `com.dio.reconhecimentofala`  
**Stack:** Java 25 (`release 25`), Maven, **Spring Boot 4.2.1** (starters modularizados), `RestClient` nativo, JUnit 5, MockMvc (`@WebMvcTest` + `@MockitoBean`), Docker (*multi-stage* `eclipse-temurin:25` *non-root*)  
**Referência:** [requirements.md](requirements.md)

---

## 1. Arquitetura do Módulo (MVP Estrito Áudio → Texto)

O módulo segue arquitetura em camadas desacopladas com Inversão de Dependência (DIP) e seleção declarativa de provedor via `@ConditionalOnProperty`, permitindo execução local **100% sem chave externa** (modo `stub`) ou integração real com a Groq (`groq`), sem banco de dados, sem resumo/LLM de chat e sem TTS (`RI-001`):

| Pacote | Componentes | Responsabilidade | Requisitos |
| :--- | :--- | :--- | :--- |
| `com.dio.reconhecimentofala.api` | `TranscricaoController`, `TranscricaoResponse`, `GlobalExceptionHandler` | Exposição HTTP `POST /api/transcricao` (`multipart/form-data`) e mapeamento padronizado RFC 7807 (`400`, `413`, `502`, `504`). | `RF-001`, `RF-004`, `RI-003` |
| `com.dio.reconhecimentofala.service` | `TranscricaoService` | Validação de borda do arquivo (nulo, 0 bytes, extensão permitida, nome válido), normalização de idioma (padrão `"pt"`), medição de latência (`tempoProcessamentoMs`) e delegação para `SpeechToTextClient`. | `RF-001`, `RF-002` |
| `com.dio.reconhecimentofala.client` | `SpeechToTextClient`, `StubSpeechToTextClient`, `GroqSpeechClient`, `GroqWhisperResponse`, `GroqApiProperties`, `GroqRestClientConfig` | Contrato DIP e duas implementações selecionadas por `speech.provider`: `stub` (padrão, offline) e `groq` (`RestClient` nativo com `connectTimeout` e `readTimeout` obrigatórios). | `RF-003`, `RI-002`, `RI-004` |

### Diagrama de Fluxo

```mermaid
flowchart LR
    Cliente["Cliente HTTP (POST /api/transcricao)"] --> Controller["TranscricaoController"]
    Controller --> Service["TranscricaoService (Validação de Borda + Latência)"]
    Service --> ClientInterface["SpeechToTextClient (Interface DIP)"]
    ClientInterface -->|"speech.provider=stub (padrão)"| StubClient["StubSpeechToTextClient (Offline, sem chave)"]
    ClientInterface -->|"speech.provider=groq"| GroqClient["GroqSpeechClient (RestClient + Timeouts)"]
    GroqClient -->|POST multipart/form-data| GroqAPI["Groq Whisper API (whisper-large-v3-turbo)"]

    Controller -. 400 / 413 / 502 / 504 .-> Advice["GlobalExceptionHandler (@RestControllerAdvice)"]
    Advice -. application/problem+json .-> Problem["ProblemDetail (RFC 7807)"]
```

### Configuração de Build, Runtime e Segurança (`RNF-001`, `RNF-003`, `RI-002`, `RI-004`)
- `pom.xml`:
  - Parent: `org.springframework.boot:spring-boot-starter-parent:4.2.1`
  - `<java.version>25</java.version>`
  - Starters modularizados: `spring-boot-starter-webmvc`, `spring-boot-starter-validation`, `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`.
  - Plugins: `maven-compiler-plugin` (`<release>25</release>`) e `maven-surefire-plugin` (`<argLine>-XX:+EnableDynamicAgentLoading -Xshare:off</argLine>`).
  - Sem Lombok.
- `application.yml`:
  - `speech.provider: ${SPEECH_PROVIDER:stub}`
  - `spring.servlet.multipart.max-file-size: 25MB`
  - `spring.servlet.multipart.max-request-size: 25MB`
  - `spring.mvc.problemdetails.enabled: true`
  - `server.error.include-stacktrace: never` e `server.error.include-exception: false`
  - `groq.api.url: ${GROQ_API_URL:https://api.groq.com/openai/v1/audio/transcriptions}`
  - `groq.api.key: ${GROQ_API_KEY:}` (nunca hardcoded — `RI-002`)
  - `groq.api.model: ${GROQ_API_MODEL:whisper-large-v3-turbo}`
  - `groq.api.connect-timeout-ms: ${GROQ_CONNECT_TIMEOUT_MS:5000}`
  - `groq.api.read-timeout-ms: ${GROQ_READ_TIMEOUT_MS:30000}`
- `Dockerfile`:
  - Multi-stage: `eclipse-temurin:25-jdk` (build via `./mvnw`) → `eclipse-temurin:25-jre` (usuário *non-root* `appuser`).

---

## 2. Modelo de Dados / DTOs (Java `record` — Stateless)

### `TranscricaoResponse` (`com.dio.reconhecimentofala.api`)
| Campo | Tipo | Descrição |
| :--- | :--- | :--- |
| `texto` | `String` | Texto transcrito pelo provedor ativo (`stub` ou `groq`) |
| `modelo` | `String` | Modelo utilizado (`stub-whisper-local` no modo `stub` ou `whisper-large-v3-turbo` no modo `groq`) |
| `idioma` | `String` | Idioma aplicado na transcrição (padrão `"pt"`) |
| `tempoProcessamentoMs` | `long` | Tempo total de processamento em milissegundos |

### `GroqWhisperResponse` (`com.dio.reconhecimentofala.client`)
| Campo | Tipo | Descrição |
| :--- | :--- | :--- |
| `text` | `String` | Campo JSON retornado pelo endpoint `/openai/v1/audio/transcriptions` da Groq |

### `GroqApiProperties` (`com.dio.reconhecimentofala.client`)
`@ConfigurationProperties(prefix = "groq.api")` em Java `record`:
- `String url`
- `String key`
- `String model`
- `long connectTimeoutMs` (validado `> 0` no construtor compacto para garantir `RI-004`)
- `long readTimeoutMs` (validado `> 0` no construtor compacto para garantir `RI-004`)

---

## 3. Contratos e Interfaces

### 3.1 Interface de Isolamento (`SpeechToTextClient`)
```java
public interface SpeechToTextClient {
    String transcrever(byte[] audioBytes, String nomeArquivo, String idioma);
    String modelo();
}
```

### 3.2 Implementação Padrão Offline (`StubSpeechToTextClient`)
- Anotada com `@Component` e `@ConditionalOnProperty(name = "speech.provider", havingValue = "stub", matchIfMissing = true)`.
- `modelo()` retorna `"stub-whisper-local"`.
- `transcrever(...)` retorna uma transcrição simulada determinística com nome do arquivo, tamanho em bytes e idioma, sem nenhuma chamada de rede ou chave de API.

### 3.3 Implementação Real Opcional (`GroqSpeechClient`)
- Anotada com `@Component` e `@ConditionalOnProperty(name = "speech.provider", havingValue = "groq")`.
- Recebe `RestClient` configurado em `GroqRestClientConfig` com `SimpleClientHttpRequestFactory` (`connectTimeout` e `readTimeout` obrigatórios).
- Monta `LinkedMultiValueMap<String, Object>`:
  - `"file"` → `ByteArrayResource(audioBytes)` sobrescrevendo `getFilename()` retornando `nomeArquivo`
  - `"model"` → `properties.model()`
  - `"language"` → `idioma`
- Envia `POST` `MediaType.MULTIPART_FORM_DATA` com header `Authorization: Bearer <key>`.
- Se `properties.key()` estiver em branco ao chamar a Groq, lança `RestClientException("Variavel de ambiente GROQ_API_KEY nao configurada.")` (mapeado para `502` sem expor segredos).
- Mapeia resposta JSON para `GroqWhisperResponse` e retorna `response.text()`.

### 3.4 Serviço de Domínio (`TranscricaoService`)
- Extensões permitidas (*case-insensitive*): `Set.of("mp3", "wav", "ogg", "m4a", "webm")`.
- Regras executadas **antes** de chamar `SpeechToTextClient`:
  1. `audio == null || audio.isEmpty()` → `IllegalArgumentException`
  2. `nomeArquivo == null || nomeArquivo.isBlank()` ou sem extensão → `IllegalArgumentException`
  3. Extensão fora de `{mp3, wav, ogg, m4a, webm}` → `IllegalArgumentException`
- Normalização de idioma: `null` ou branco → `"pt"`; caso contrário `trim().toLowerCase(Locale.ROOT)`.
- Mede latência com `System.nanoTime()` e retorna `TranscricaoResponse`.

### 3.5 Contrato HTTP REST (`POST /api/transcricao`)
- **Consumes:** `multipart/form-data`
- **Parâmetros:** `audio` (`MultipartFile`, obrigatório) e `idioma` (`String`, opcional, padrão `"pt"`).
- **Respostas:**
  - `200 OK` (`application/json`): `TranscricaoResponse`
  - `400 Bad Request` (`application/problem+json`): `IllegalArgumentException`, `MissingServletRequestPartException`, `MissingServletRequestParameterException`
  - `413 Content Too Large` (`application/problem+json`, `HttpStatus.CONTENT_TOO_LARGE`): `MaxUploadSizeExceededException`
  - `504 Gateway Timeout` (`application/problem+json`): `ResourceAccessException` cuja cadeia de causas contém `SocketTimeoutException` ou `HttpTimeoutException`
  - `502 Bad Gateway` (`application/problem+json`): demais `RestClientException`
  - `500 Internal Server Error` (`application/problem+json`): fallback genérico sem stack trace (`RI-003`)

---

## 4. Fluxo de Dados e Tratamento de Erros

1. Cliente envia `POST /api/transcricao` com parte `audio` e opcionalmente `idioma`.
2. Se o upload exceder `25MB` → `MaxUploadSizeExceededException` → **413** (`ProblemDetail`).
3. Se a parte `audio` estiver ausente → `MissingServletRequestPartException` → **400** (`ProblemDetail`).
4. `TranscricaoController` delega para `TranscricaoService.transcrever(audio, idioma)`.
5. `TranscricaoService` valida arquivo (`0 bytes`, nome, extensão). Se inválido → `IllegalArgumentException` → **400** (`ProblemDetail`).
6. `TranscricaoService` invoca `SpeechToTextClient` (`StubSpeechToTextClient` por padrão ou `GroqSpeechClient` quando `speech.provider=groq`).
7. Em caso de timeout externo → `ResourceAccessException` (causa timeout) → **504** (`ProblemDetail`).
8. Em caso de outra falha externa → `RestClientException` → **502** (`ProblemDetail`).
9. Em caso de sucesso → `200 OK` com `TranscricaoResponse(texto, modelo, idioma, tempoProcessamentoMs)`.

---

## 5. Estratégia de Testabilidade e Qualidade (100% Offline — Regra 50/50)

- **Testes Unitários (`TranscricaoServiceTest`):** mock de `SpeechToTextClient` validando extensões permitidas (`mp3`, `wav`, `ogg`, `m4a`, `webm`, case-insensitive), idioma padrão `"pt"` e customizado, arquivo nulo, `0 bytes`, sem nome/extensão e extensões proibidas (`.txt`, `.pdf`) com `verifyNoInteractions`.
- **Testes Unitários de Provedores (`GroqSpeechClientTest`):**
  - Testa `StubSpeechToTextClient` offline (retorno determinístico e `modelo() == "stub-whisper-local"`).
  - Testa `GroqSpeechClient` com `MockRestServiceServer` (100% offline!) validando envio `POST multipart/form-data`, header `Authorization: Bearer ...`, presença de `filename` no `ByteArrayResource`, mapeamento de `GroqWhisperResponse`, falha com chave vazia, timeout obrigatório (`RI-004`) e auditoria de ausência de chaves `gsk_` hardcoded (`RI-002`).
  - Testa ativação condicional com `ApplicationContextRunner`: `speech.provider` ausente/`stub` registra `StubSpeechToTextClient`; `speech.provider=groq` registra `GroqSpeechClient`.
- **Testes de Contrato Web (`TranscricaoControllerTest`):** `@WebMvcTest(controllers = TranscricaoController.class)` (`org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`) + `@MockitoBean` (`SpeechToTextClient`) + `@Import(TranscricaoService.class)` cobrindo `200` (`.mp3`/`.wav`), `400` (`0 bytes`, `.txt`, arquivo ausente), `413`, `502`, `504` e ausência de `$.trace` (`RI-003`).

### Matriz de Rastreabilidade (`Requisito -> Casos de Teste`)

| Requisito | Fluxo Positivo (50%) | Fluxo Negativo / Inverso (50%) | Classe de Teste |
| :--- | :--- | :--- | :--- |
| `RF-001` | CT-01 (`200 OK` `.mp3`/`.wav`, idioma `"pt"` e customizado) | CT-02 (`400` parte `audio` ausente) | `TranscricaoControllerTest` |
| `RF-002` | CT-03 (`mp3`, `wav`, `ogg`, `m4a`, `webm`, case-insensitive) | CT-04 (`0 bytes`), CT-05 (nulo/sem nome/sem extensão), CT-06 (`.txt`/`.pdf`), CT-07 (`413` > 25MB) | `TranscricaoServiceTest`, `TranscricaoControllerTest` |
| `RF-003` | CT-08 (`StubSpeechToTextClient` padrão + `@ConditionalOnProperty` `stub`/`groq`), CT-09 (`GroqSpeechClient` via `MockRestServiceServer` com `ByteArrayResource.getFilename()`) | CT-10 (chave ausente), CT-11 (`502` falha Groq), CT-12 (`504` timeout) | `GroqSpeechClientTest`, `TranscricaoControllerTest` |
| `RF-004` / `RI-003` | — | CT-02 (`400`), CT-07 (`413`), CT-11 (`502`), CT-12 (`504`) — `application/problem+json` sem `$.trace` | `TranscricaoControllerTest` |
| `RI-001` | — | CT-13 (auditoria de escopo: sem BD, chat LLM ou TTS) | Verificação estática + `/qa-sdd` |
| `RI-002` | — | CT-14 (auditoria: nenhuma chave `gsk_` hardcoded no código/testes) | `GroqSpeechClientTest` |
| `RI-004` | CT-15 (`connectTimeoutMs` e `readTimeoutMs` > 0 configurados) | CT-16 (rejeita timeout `<= 0`) | `GroqSpeechClientTest` |
| `RF-005`, `RNF-001..003` | `README.md` (Mermaid, modo `stub` e `groq`, `curl.exe`), `.env.example`, `Dockerfile` multi-stage non-root, `mvn clean test` | Fechamento `/qa-sdd` em `docs/qa/` | Verificação Maven + `/qa-sdd` |
