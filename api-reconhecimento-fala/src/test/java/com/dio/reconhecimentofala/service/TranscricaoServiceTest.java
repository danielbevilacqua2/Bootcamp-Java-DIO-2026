package com.dio.reconhecimentofala.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.dio.reconhecimentofala.api.TranscricaoResponse;
import com.dio.reconhecimentofala.client.SpeechToTextClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;

class TranscricaoServiceTest {

    private SpeechToTextClient speechToTextClient;
    private TranscricaoService transcricaoService;

    @BeforeEach
    void setUp() {
        speechToTextClient = mock(SpeechToTextClient.class);
        transcricaoService = new TranscricaoService(speechToTextClient);
    }

    @ParameterizedTest
    @ValueSource(strings = {"audio.mp3", "audio.wav", "audio.ogg", "audio.m4a", "audio.webm", "GRAVACAO.MP3", "VOZ.WAV"})
    @DisplayName("Deve aceitar todas as extensoes de audio permitidas (case-insensitive) e retornar TranscricaoResponse")
    void deveAceitarExtensoesPermitidas(String nomeArquivo) {
        MockMultipartFile arquivo = new MockMultipartFile(
                "audio",
                nomeArquivo,
                "audio/mpeg",
                "conteudo-binario-audio".getBytes()
        );
        when(speechToTextClient.modelo()).thenReturn("stub-whisper-local");
        when(speechToTextClient.transcrever(any(byte[].class), eq(nomeArquivo), eq("pt")))
                .thenReturn("Ola mundo em Java 25");

        TranscricaoResponse response = transcricaoService.transcrever(arquivo, null);

        assertEquals("Ola mundo em Java 25", response.texto());
        assertEquals("stub-whisper-local", response.modelo());
        assertEquals("pt", response.idioma());
        assertTrue(response.tempoProcessamentoMs() >= 0);
        verify(speechToTextClient).transcrever(any(byte[].class), eq(nomeArquivo), eq("pt"));
    }

    @Test
    @DisplayName("Deve normalizar idioma explicito para minusculas e usar pt quando idioma for branco")
    void deveNormalizarIdioma() {
        MockMultipartFile arquivo = new MockMultipartFile(
                "audio",
                "fala.wav",
                "audio/wav",
                "bytes-de-audio".getBytes()
        );
        when(speechToTextClient.modelo()).thenReturn("whisper-large-v3-turbo");
        when(speechToTextClient.transcrever(any(byte[].class), eq("fala.wav"), eq("en")))
                .thenReturn("Hello Spring Boot 4");
        when(speechToTextClient.transcrever(any(byte[].class), eq("fala.wav"), eq("pt")))
                .thenReturn("Ola Spring Boot 4");

        TranscricaoResponse emIngles = transcricaoService.transcrever(arquivo, "  EN  ");
        TranscricaoResponse padrao = transcricaoService.transcrever(arquivo, "   ");

        assertEquals("en", emIngles.idioma());
        assertEquals("pt", padrao.idioma());
    }

    @Test
    @DisplayName("Deve rejeitar arquivo nulo sem acionar SpeechToTextClient")
    void deveRejeitarArquivoNulo() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> transcricaoService.transcrever(null, "pt")
        );

        assertTrue(ex.getMessage().contains("vazio"));
        verifyNoInteractions(speechToTextClient);
    }

    @Test
    @DisplayName("Deve rejeitar arquivo de 0 bytes sem acionar SpeechToTextClient")
    void deveRejeitarArquivoVazio() {
        MockMultipartFile arquivoVazio = new MockMultipartFile(
                "audio",
                "vazio.mp3",
                "audio/mpeg",
                new byte[0]
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> transcricaoService.transcrever(arquivoVazio, "pt")
        );

        assertTrue(ex.getMessage().contains("0 bytes"));
        verifyNoInteractions(speechToTextClient);
    }

    @ParameterizedTest
    @ValueSource(strings = {"documento.txt", "contrato.pdf", "script.exe", "imagem.png"})
    @DisplayName("Deve rejeitar extensoes invalidas sem acionar SpeechToTextClient")
    void deveRejeitarExtensoesInvalidas(String nomeInvalido) {
        MockMultipartFile arquivoInvalido = new MockMultipartFile(
                "audio",
                nomeInvalido,
                "application/octet-stream",
                "conteudo-nao-audio".getBytes()
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> transcricaoService.transcrever(arquivoInvalido, "pt")
        );

        assertTrue(ex.getMessage().contains("nao suportada"));
        verifyNoInteractions(speechToTextClient);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "sem_extensao", ".mp3", "arquivo."})
    @DisplayName("Deve rejeitar arquivo sem nome ou sem extensao valida sem acionar SpeechToTextClient")
    void deveRejeitarArquivoSemNomeOuExtensao(String nomeInvalido) {
        MockMultipartFile arquivo = new MockMultipartFile(
                "audio",
                nomeInvalido,
                "audio/mpeg",
                "bytes".getBytes()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> transcricaoService.transcrever(arquivo, "pt")
        );

        verifyNoInteractions(speechToTextClient);
    }
}
