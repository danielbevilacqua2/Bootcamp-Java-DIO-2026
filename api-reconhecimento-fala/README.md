# API Inteligente de Reconhecimento de Fala (Speech-to-Text)

API REST em **Java 25 + Spring Boot 4.2.1** (MVP estrito **Áudio → Texto**) com arquitetura desacoplada por interface (`SpeechToTextClient`), validação rigorosa de borda e tratamento padronizado de erros **RFC 7807 (`ProblemDetail`)**.

Funciona **100% localmente sem nenhuma chave de API** no modo padrão (`stub`), e suporta ativação imediata da integração real com a **Groq Whisper API (`whisper-large-v3-turbo`)** via variável de ambiente.

---

## 1. Arquitetura

```mermaid
flowchart LR
    Cliente["Cliente HTTP (POST /api/transcricao)"] --> Controller["TranscricaoController"]
    Controller --> Service["TranscricaoService (Validação de Borda + Latência)"]
    Service --> Interface["SpeechToTextClient (Interface DIP)"]
    Interface -->|"speech.provider=stub (padrão)"| Stub["StubSpeechToTextClient (Offline, sem chave)"]
    Interface -->|"speech.provider=groq"| GroqClient["GroqSpeechClient (RestClient + Timeouts)"]
    GroqClient -->|POST multipart/form-data| GroqAPI["Groq Whisper API (whisper-large-v3-turbo)"]

    Controller -. 400 / 413 / 502 / 504 .-> Advice["GlobalExceptionHandler (@RestControllerAdvice)"]
    Advice -. application/problem+json .-> Problem["ProblemDetail (RFC 7807)"]
```

### Escopo Estrito (MVP)
- **Incluído:** Upload `multipart/form-data` (`mp3`, `wav`, `ogg`, `m4a`, `webm`, limite `25MB`), `RestClient` nativo com `connectTimeout` e `readTimeout` obrigatórios, `ProblemDetail` (`400`, `413`, `502`, `504`), testes 100% offline (50/50) e container *non-root*.
- **Fora de escopo:** Resumo de texto, LLM de chat, banco de dados e Text-to-Speech (TTS).

---

## 2. Como Executar

### Pré-requisitos
- **Java 25** (Eclipse Temurin 25 ou compatível)
- **Maven 3.9+** (ou `./mvnw`)
- **Docker** (opcional)

### Executar a suíte de testes (100% offline, sem chave)
```bash
mvn clean test
```

### Modo 1 — Execução Local sem Chave de API (`stub`, padrão)
```powershell
mvn spring-boot:run
```
Nenhuma variável de ambiente é necessária: `speech.provider` assume `stub` automaticamente (`StubSpeechToTextClient`).

### Modo 2 — Execução Real com Groq Whisper API (Opcional)
1. Acesse [https://console.groq.com](https://console.groq.com) e faça login.
2. No menu **API Keys**, clique em **Create API Key** e copie sua chave (formato `gsk_...`).
3. No **Windows PowerShell**, defina as variáveis na sessão (sem salvar chave no Git) e suba a API:
```powershell
$env:SPEECH_PROVIDER="groq"
$env:GROQ_API_KEY="sua_chave_aqui"
mvn spring-boot:run
```
Consulte também [.env.example](./.env.example).

### Executar com Docker (*multi-stage*, runtime *non-root*)
```powershell
docker build -t api-reconhecimento-fala:1.0.0 .

# Modo stub (sem chave):
docker run --rm -p 8080:8080 api-reconhecimento-fala:1.0.0

# Modo Groq (com chave via variavel de ambiente):
docker run --rm -p 8080:8080 -e SPEECH_PROVIDER=groq -e GROQ_API_KEY="sua_chave_aqui" api-reconhecimento-fala:1.0.0
```

---

## 3. Exemplos de Teste via `curl.exe` (Windows PowerShell)

**1. Transcrição de áudio válido (`.mp3`, idioma padrão `pt` — HTTP `200 OK`):**
```powershell
curl.exe -i -X POST "http://localhost:8080/api/transcricao" `
  -F "audio=@C:\caminho\para\exemplo.mp3"
```

**2. Transcrição informando idioma (`en` — HTTP `200 OK`):**
```powershell
curl.exe -i -X POST "http://localhost:8080/api/transcricao" `
  -F "audio=@C:\caminho\para\sample.wav" `
  -F "idioma=en"
```

**3. Extensão inválida (`.txt` — HTTP `400 Bad Request` RFC 7807):**
```powershell
curl.exe -i -X POST "http://localhost:8080/api/transcricao" `
  -F "audio=@C:\caminho\para\notas.txt"
```

**4. Sem enviar o campo `audio` (HTTP `400 Bad Request` RFC 7807):**
```powershell
curl.exe -i -X POST "http://localhost:8080/api/transcricao"
```
