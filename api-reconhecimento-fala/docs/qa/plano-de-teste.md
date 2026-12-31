# Plano de Teste — API Inteligente de Reconhecimento de Fala (Speech-to-Text)

- **ID do Plano:** `PT-SPEECH-TO-TEXT-v1.0`
- **Versão da Spec (`requirements.md` / `design.md`):** `v1.0` (Java 25 + Spring Boot 4.2.1)
- **Objetivo:** Validar 100% offline a aderência do MVP estrito Áudio → Texto (`api-reconhecimento-fala`) aos requisitos funcionais (`RF-001` a `RF-005`), não funcionais (`RNF-001` a `RNF-003`) e requisitos inversos (`RI-001` a `RI-004`) seguindo a regra 50/50 do Modelo V.

---

## Escopo

- **Recursos a Serem Testados:**
  - `RF-001` — Endpoint `POST /api/transcricao` (`multipart/form-data`, `audio` obrigatório, `idioma` opcional padrão `"pt"`, `TranscricaoResponse`).
  - `RF-002` — Validação de borda em `TranscricaoService` (nulo, `0 bytes`, nome/extensão ausente, extensões permitidas `mp3`/`wav`/`ogg`/`m4a`/`webm`, limite `25MB`).
  - `RF-003` — Provedores desacoplados atrás de `SpeechToTextClient` (`StubSpeechToTextClient` padrão e `GroqSpeechClient` opcional via `@ConditionalOnProperty` + `RestClient` com timeouts).
  - `RF-004` — `GlobalExceptionHandler` RFC 7807 (`400`, `413`, `502`, `504`).
  - `RF-005` — `README.md` (Mermaid, modo `stub` e `groq`, `curl.exe`) e `.env.example`.
  - `RNF-001..003` — Stack Java 25 (`release 25`, surefire `argLine`), Spring Boot `4.2.1` modular, sem Lombok, testes 100% offline 50/50 e `Dockerfile` multi-stage *non-root*.
  - `RI-001..004` — Escopo estrito, zero chaves hardcoded, zero stack trace e timeout obrigatório (`> 0`).
- **Recursos a Não Serem Testados (com justificativa):**
  - Chamadas reais à internet/Groq durante a suíte de testes — testes são 100% offline por design (`MockRestServiceServer` + `@MockitoBean`).
  - Persistência em banco, resumo LLM ou TTS — explicitamente fora de escopo (`RI-001`).

---

## Estratégia e Níveis

| Nível / Tipo | Técnica | Ferramenta | Critério de Cobertura |
| :--- | :--- | :--- | :--- |
| Unidade (`service/`) | Caixa Branca + Partição de Equivalência | JUnit 5 + Mockito (`TranscricaoServiceTest`) | Extensões válidas/inválidas, `0 bytes`, nulo, idioma e `verifyNoInteractions` |
| Unidade / Integração Offline (`client/`) | Stub + `MockRestServiceServer` + `ApplicationContextRunner` | Spring Test (`GroqSpeechClientTest`) | `StubSpeechToTextClient`, seleção `@ConditionalOnProperty`, multipart Groq, timeouts (`RI-004`) e auditoria `RI-002` |
| Contrato Web (`api/`) | Caixa Preta (50/50) | `@WebMvcTest` (Spring Boot 4) + `@MockitoBean` (`TranscricaoControllerTest`) | `200`, `400`, `413`, `502`, `504` em `ProblemDetail` sem `$.trace` |
| Regressão / Fumaça | Automatizada | `mvn clean test` (Surefire 3.6.1) | 100% de passagem, 0 falhas, 0 erros |

---

## Critérios de Controle

- **Entrada:** `requirements.md`, `design.md` e `tasks.md` aprovados e compilação Java 25 limpa.
- **Saída (Conclusão):** 100% dos CTs executados e aprovados offline, 0 defeitos `Críticos` ou `Alto Risco` abertos.
- **Suspensão:** Falha de compilação ou quebra na inicialização do slice `@WebMvcTest`.
- **Retomada:** Correção aplicada + reexecução completa de `mvn clean test`.

---

## Ambiente, Massa de Dados e Riscos

- **Ambiente:** Windows 11, OpenJDK Temurin 25.0.5.1, Apache Maven 3.10.2, Spring Boot `4.2.1` (`webmvc`, `validation`, `test`, `webmvc-test`).
- **Massa de Dados:**
  - *Válidos:* `.mp3`, `.wav`, `.ogg`, `.m4a`, `.webm`, `.MP3`, `.WAV`; idiomas `null`, `"   "`, `"pt"`, `"en"`, `"  EN  "`.
  - *Inválidos / Limites:* arquivo nulo, `0 bytes`, sem nome (`""`, `"   "`), sem extensão (`"sem_extensao"`, `".mp3"`, `"arquivo."`), extensões proibidas (`.txt`, `.pdf`, `.exe`, `.png`), parte `audio` ausente, `MaxUploadSizeExceededException` (`25MB`), `RestClientException`, `SocketTimeoutException`, timeouts `0` e `-1`.
- **Riscos e Contingências:**
  - *Dependência de API externa:* mitigada com `StubSpeechToTextClient` como padrão e `MockRestServiceServer` nos testes do `GroqSpeechClient`.
