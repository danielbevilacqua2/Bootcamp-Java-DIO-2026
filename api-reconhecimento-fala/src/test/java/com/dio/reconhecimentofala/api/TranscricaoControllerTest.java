package com.dio.reconhecimentofala.api;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dio.reconhecimentofala.client.SpeechToTextClient;
import com.dio.reconhecimentofala.service.TranscricaoService;
import java.net.SocketTimeoutException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@WebMvcTest(controllers = TranscricaoController.class)
@Import({TranscricaoService.class, GlobalExceptionHandler.class})
class TranscricaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SpeechToTextClient speechToTextClient;

    @Test
    @DisplayName("POST /api/transcricao deve retornar HTTP 200 para arquivo .mp3 com idioma padrao pt")
    void deveRetornarHttp200ParaMp3() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
                "audio",
                "comando.mp3",
                "audio/mpeg",
                "bytes-mp3-simulados".getBytes()
        );
        when(speechToTextClient.modelo()).thenReturn("stub-whisper-local");
        when(speechToTextClient.transcrever(any(byte[].class), eq("comando.mp3"), eq("pt")))
                .thenReturn("Transcricao bem sucedida");

        mockMvc.perform(multipart("/api/transcricao").file(audio))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.texto").value("Transcricao bem sucedida"))
                .andExpect(jsonPath("$.modelo").value("stub-whisper-local"))
                .andExpect(jsonPath("$.idioma").value("pt"))
                .andExpect(jsonPath("$.tempoProcessamentoMs").isNumber());
    }

    @Test
    @DisplayName("POST /api/transcricao deve retornar HTTP 200 para arquivo .wav com idioma explicito")
    void deveRetornarHttp200ParaWavComIdiomaExplicito() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
                "audio",
                "sample.wav",
                "audio/wav",
                "bytes-wav-simulados".getBytes()
        );
        when(speechToTextClient.modelo()).thenReturn("whisper-large-v3-turbo");
        when(speechToTextClient.transcrever(any(byte[].class), eq("sample.wav"), eq("en")))
                .thenReturn("Speech recognition working");

        mockMvc.perform(multipart("/api/transcricao")
                        .file(audio)
                        .param("idioma", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texto").value("Speech recognition working"))
                .andExpect(jsonPath("$.modelo").value("whisper-large-v3-turbo"))
                .andExpect(jsonPath("$.idioma").value("en"));
    }

    @Test
    @DisplayName("POST /api/transcricao deve retornar HTTP 400 (ProblemDetail) para arquivo vazio (0 bytes)")
    void deveRetornarHttp400ParaArquivoVazio() throws Exception {
        MockMultipartFile audioVazio = new MockMultipartFile(
                "audio",
                "silencio.mp3",
                "audio/mpeg",
                new byte[0]
        );

        mockMvc.perform(multipart("/api/transcricao").file(audioVazio))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Arquivo de audio invalido"))
                .andExpect(jsonPath("$.detail", containsString("0 bytes")))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/transcricao deve retornar HTTP 400 (ProblemDetail) para extensao invalida (.txt)")
    void deveRetornarHttp400ParaExtensaoInvalida() throws Exception {
        MockMultipartFile arquivoTxt = new MockMultipartFile(
                "audio",
                "notas.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "isto nao e um audio".getBytes()
        );

        mockMvc.perform(multipart("/api/transcricao").file(arquivoTxt))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Arquivo de audio invalido"))
                .andExpect(jsonPath("$.detail", containsString(".txt")))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/transcricao deve retornar HTTP 400 (ProblemDetail) quando parte audio estiver ausente")
    void deveRetornarHttp400QuandoAudioAusente() throws Exception {
        mockMvc.perform(multipart("/api/transcricao"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Parametro obrigatorio ausente"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/transcricao deve retornar HTTP 413 (ProblemDetail) quando limite de 25MB for excedido")
    void deveRetornarHttp413ParaArquivoAcimaDoLimite() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
                "audio",
                "grande.mp3",
                "audio/mpeg",
                "bytes-grandes".getBytes()
        );
        when(speechToTextClient.transcrever(any(byte[].class), eq("grande.mp3"), eq("pt")))
                .thenThrow(new MaxUploadSizeExceededException(26_214_400L));

        mockMvc.perform(multipart("/api/transcricao").file(audio))
                .andExpect(status().isContentTooLarge())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(413))
                .andExpect(jsonPath("$.title").value("Arquivo excede o limite permitido"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/transcricao deve retornar HTTP 502 (ProblemDetail) em falha externa da Groq")
    void deveRetornarHttp502EmFalhaExterna() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
                "audio",
                "fala.mp3",
                "audio/mpeg",
                "bytes-mp3".getBytes()
        );
        when(speechToTextClient.transcrever(any(byte[].class), eq("fala.mp3"), eq("pt")))
                .thenThrow(new RestClientException("Erro HTTP 503 da Groq"));

        mockMvc.perform(multipart("/api/transcricao").file(audio))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.title").value("Falha no servico de transcricao"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/transcricao deve retornar HTTP 504 (ProblemDetail) em timeout externo")
    void deveRetornarHttp504EmTimeoutExterno() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
                "audio",
                "lento.wav",
                "audio/wav",
                "bytes-wav".getBytes()
        );
        when(speechToTextClient.transcrever(any(byte[].class), eq("lento.wav"), eq("pt")))
                .thenThrow(new ResourceAccessException(
                        "I/O error on POST request",
                        new SocketTimeoutException("Read timed out")
                ));

        mockMvc.perform(multipart("/api/transcricao").file(audio))
                .andExpect(status().isGatewayTimeout())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(504))
                .andExpect(jsonPath("$.title").value("Timeout no servico de transcricao"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }
}
