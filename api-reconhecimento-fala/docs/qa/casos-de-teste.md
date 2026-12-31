# Matriz de Rastreabilidade e Casos de Teste

**Plano Vinculado:** `PT-SPEECH-TO-TEXT-v1.0`  
**Regra 50/50:** 100% dos requisitos (`RF-001..005`, `RNF-001..003`, `RI-001..004`) rastreados entre cenários positivos e negativos/inversos, executados 100% offline.

---

## 1. Matriz de Rastreabilidade

| ID Requisito | Descrição Resumida | Fluxo / Camada | Casos de Teste Vinculados |
| :--- | :--- | :--- | :--- |
| `RF-001` | `POST /api/transcricao` + `TranscricaoResponse` | `api/` (`@WebMvcTest`) | `CT-001`, `CT-002`, `CT-005` |
| `RF-002` | Validação de borda (`0 bytes`, extensões, `25MB`) | `service/` + `api/` | `CT-003`, `CT-004`, `CT-006`, `CT-007`, `CT-008`, `CT-009` |
| `RF-003` | `SpeechToTextClient` (`stub` padrão + `groq` opcional via `RestClient`) | `client/` | `CT-010`, `CT-011`, `CT-012`, `CT-013`, `CT-014` |
| `RF-004` | `GlobalExceptionHandler` RFC 7807 (`400`, `413`, `502`, `504`) | `api/` (`@WebMvcTest`) | `CT-005`, `CT-007`, `CT-008`, `CT-009`, `CT-015`, `CT-016` |
| `RF-005` | `README.md` (Mermaid, `stub`/`groq`, `curl.exe`) + `.env.example` | Documentação | `CT-019` |
| `RNF-001` | Java 25 (`release 25`), Surefire `argLine`, Spring Boot `4.2.1` modular, sem Lombok | Build Maven | `CT-020` |
| `RNF-002` | Testes 100% offline 50/50 + `/qa-sdd` | Regressão | `CT-001` a `CT-018`, `CT-020` |
| `RNF-003` | `Dockerfile` multi-stage `eclipse-temurin:25` non-root + `.dockerignore` | Containerização | `CT-021` |
| `RI-001` *(Inverso)* | Escopo estrito (sem resumo, chat LLM, BD ou TTS) | Arquitetura / `pom.xml` | `CT-020` |
| `RI-002` *(Inverso)* | Zero chaves reais hardcoded | Auditoria `src/` | `CT-017` |
| `RI-003` *(Inverso)* | Zero vazamento de stack trace (`$.trace` ausente) e sem HTTP 500 para falhas mapeadas | `api/` (`@WebMvcTest`) | `CT-005`, `CT-007`, `CT-008`, `CT-009`, `CT-015`, `CT-016` |
| `RI-004` *(Inverso)* | Timeout obrigatório (`connect` e `read` > 0) no `RestClient` | `client/` | `CT-018` |

---

## 2. Tabela de Casos de Teste

| ID | Requisito / Cenário | Tipo (50/50) | Pré-condições | Dados de Entrada | Procedimento | Resultado Esperado | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `CT-001` | `RF-001` — Upload `.mp3` idioma padrão `pt` | Positivo | `@WebMvcTest` + `@MockitoBean` | `comando.mp3` (bytes válidos), sem `idioma` | `POST /api/transcricao` | HTTP `200`, `idioma="pt"`, `texto`, `modelo`, `tempoProcessamentoMs` | **Aprovado** |
| `CT-002` | `RF-001` — Upload `.wav` idioma explícito `en` | Positivo | `@WebMvcTest` + `@MockitoBean` | `sample.wav`, `idioma=en` | `POST /api/transcricao` | HTTP `200`, `idioma="en"` e texto transcrito | **Aprovado** |
| `CT-003` | `RF-002` — Extensões válidas case-insensitive | Positivo | `TranscricaoServiceTest` | `mp3`, `wav`, `ogg`, `m4a`, `webm`, `MP3`, `WAV` | Chamar `transcrever(...)` | Todas aceitas e delegadas ao `SpeechToTextClient` | **Aprovado** |
| `CT-004` | `RF-002` — Normalização de idioma | Positivo | `TranscricaoServiceTest` | `"  EN  "` e `"   "` | Chamar `transcrever(...)` | Normaliza para `"en"` e `"pt"` respectivamente | **Aprovado** |
| `CT-005` | `RF-001`/`RF-004`/`RI-003` — Parte `audio` ausente | Negativo | `@WebMvcTest` | Requisição multipart sem parte `audio` | `POST /api/transcricao` | HTTP `400` (`application/problem+json`), sem `$.trace` | **Aprovado** |
| `CT-006` | `RF-002` — Arquivo nulo, sem nome ou sem extensão | Negativo | `TranscricaoServiceTest` | `null`, `""`, `"   "`, `"sem_extensao"`, `".mp3"`, `"arquivo."` | Chamar `transcrever(...)` | Lança `IllegalArgumentException` + `verifyNoInteractions` | **Aprovado** |
| `CT-007` | `RF-002`/`RF-004`/`RI-003` — Arquivo vazio (`0 bytes`) | Negativo | Unitário + `@WebMvcTest` | `silencio.mp3` (`byte[0]`) | Chamar service e `POST /api/transcricao` | `IllegalArgumentException` / HTTP `400` `ProblemDetail`, sem `$.trace` | **Aprovado** |
| `CT-008` | `RF-002`/`RF-004`/`RI-003` — Extensão inválida (`.txt`/`.pdf`/`.exe`/`.png`) | Negativo | Unitário + `@WebMvcTest` | `notas.txt`, `contrato.pdf`, etc. | Chamar service e `POST /api/transcricao` | `IllegalArgumentException` / HTTP `400` `ProblemDetail`, sem `$.trace` | **Aprovado** |
| `CT-009` | `RF-002`/`RF-004`/`RI-003` — Limite `25MB` excedido | Negativo | `@WebMvcTest` | `MaxUploadSizeExceededException(25MB)` | `POST /api/transcricao` | HTTP `413 Content Too Large` (`ProblemDetail`), sem `$.trace` | **Aprovado** |
| `CT-010` | `RF-003` — `StubSpeechToTextClient` offline | Positivo | Unitário | `teste.mp3`, `idioma="pt"` | Chamar `stub.transcrever(...)` | Retorna transcrição `[STUB]` e `modelo="stub-whisper-local"` | **Aprovado** |
| `CT-011` | `RF-003` — Ativação padrão `stub` (`@ConditionalOnProperty`) | Positivo | `ApplicationContextRunner` | Sem `speech.provider` | Subir contexto de teste | Registra `StubSpeechToTextClient` e não registra `GroqSpeechClient` | **Aprovado** |
| `CT-012` | `RF-003` — Ativação condicional `groq` | Positivo | `ApplicationContextRunner` | `speech.provider=groq` | Subir contexto de teste | Registra `GroqSpeechClient` e `groqRestClient` | **Aprovado** |
| `CT-013` | `RF-003` — `GroqSpeechClient` POST multipart offline | Positivo | `MockRestServiceServer` | `reuniao.mp3`, token de teste | Chamar `client.transcrever(...)` | Envia `POST` com `Authorization: Bearer ...` e mapeia `GroqWhisperResponse.text()` | **Aprovado** |
| `CT-014` | `RF-003` — `GroqSpeechClient` com `GROQ_API_KEY` vazia | Negativo | Unitário | `key="   "` | Chamar `client.transcrever(...)` | Lança `RestClientException` citando `GROQ_API_KEY` | **Aprovado** |
| `CT-015` | `RF-004`/`RI-003` — Falha externa (`RestClientException`) | Negativo | `@WebMvcTest` | Mock lança `RestClientException` | `POST /api/transcricao` | HTTP `502 Bad Gateway` (`ProblemDetail`), sem `$.trace` | **Aprovado** |
| `CT-016` | `RF-004`/`RI-003` — Timeout externo (`SocketTimeoutException`) | Negativo | `@WebMvcTest` | Mock lança `ResourceAccessException(SocketTimeoutException)` | `POST /api/transcricao` | HTTP `504 Gateway Timeout` (`ProblemDetail`), sem `$.trace` | **Aprovado** |
| `CT-017` | `RI-002` — Zero chaves reais hardcoded | Inverso | Arquivos em `src/` | Varredura de todos os arquivos de `src/` | Buscar prefixo real de chave Groq | 0 ocorrências encontradas | **Aprovado** |
| `CT-018` | `RI-004` — Timeout obrigatório `> 0` | Inverso | `GroqApiProperties` | `connectTimeoutMs=0`, `readTimeoutMs=-1` | Instanciar `GroqApiProperties` | Lança `IllegalArgumentException` | **Aprovado** |
| `CT-019` | `RF-005` — `README.md` e `.env.example` | Positivo | Inspeção estática | `README.md`, `.env.example` | Verificar Mermaid, modo `stub`/`groq`, `curl.exe` | Documentação completa e alinhada | **Aprovado** |
| `CT-020` | `RNF-001`/`RNF-002`/`RI-001` — Build Maven Java 25 + Boot 4.2.1 | Positivo | JDK 25 + Maven | `mvn clean test` | Executar regressão completa | `BUILD SUCCESS`, 34/34 testes, `release 25`, sem BD/LLM/TTS | **Aprovado** |
| `CT-021` | `RNF-003` — `Dockerfile` multi-stage non-root + `.dockerignore` | Positivo | Inspeção estática | `Dockerfile`, `.dockerignore` | Validar `eclipse-temurin:25-jdk` → `25-jre` + `USER appuser` | Conforme especificação | **Aprovado** |
