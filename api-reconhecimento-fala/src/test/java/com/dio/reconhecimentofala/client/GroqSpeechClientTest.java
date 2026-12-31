package com.dio.reconhecimentofala.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class GroqSpeechClientTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(
                    TestPropertiesConfig.class,
                    StubSpeechToTextClient.class,
                    GroqRestClientConfig.class,
                    GroqSpeechClient.class
            )
            .withPropertyValues(
                    "groq.api.url=https://api.groq.com/openai/v1/audio/transcriptions",
                    "groq.api.model=whisper-large-v3-turbo",
                    "groq.api.connect-timeout-ms=5000",
                    "groq.api.read-timeout-ms=30000"
            );

    @Test
    @DisplayName("StubSpeechToTextClient deve transcrever localmente sem chave externa")
    void deveExecutarStubOffline() {
        StubSpeechToTextClient stub = new StubSpeechToTextClient();

        String texto = stub.transcrever("audio-teste".getBytes(), "teste.mp3", "pt");

        assertEquals("stub-whisper-local", stub.modelo());
        assertTrue(texto.contains("[STUB]"));
        assertTrue(texto.contains("teste.mp3"));
        assertTrue(texto.contains("idioma=pt"));
    }

    @Test
    @DisplayName("Quando speech.provider nao e informado, deve ativar StubSpeechToTextClient por padrao")
    void deveAtivarStubPorPadrao() {
        contextRunner.run(context -> {
            assertTrue(context.containsBean("stubSpeechToTextClient"));
            assertFalse(context.containsBean("groqSpeechClient"));
            assertInstanceOf(StubSpeechToTextClient.class, context.getBean(SpeechToTextClient.class));
        });
    }

    @Test
    @DisplayName("Quando speech.provider=groq, deve ativar GroqSpeechClient com RestClient configurado")
    void deveAtivarGroqQuandoConfigurado() {
        contextRunner
                .withPropertyValues("speech.provider=groq")
                .run(context -> {
                    assertFalse(context.containsBean("stubSpeechToTextClient"));
                    assertTrue(context.containsBean("groqSpeechClient"));
                    assertTrue(context.containsBean("groqRestClient"));
                    assertInstanceOf(GroqSpeechClient.class, context.getBean(SpeechToTextClient.class));
                });
    }

    @Test
    @DisplayName("GroqSpeechClient deve enviar POST multipart com Bearer token e mapear GroqWhisperResponse (offline)")
    void deveEnviarRequisicaoMultipartParaGroqOffline() {
        String url = "https://api.groq.com/openai/v1/audio/transcriptions";
        GroqApiProperties props = new GroqApiProperties(
                url,
                "chave-simulada-teste",
                "whisper-large-v3-turbo",
                5000,
                30000
        );

        RestClient.Builder builder = RestClient.builder().baseUrl(url);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GroqSpeechClient client = new GroqSpeechClient(builder.build(), props);

        server.expect(requestTo(url))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer chave-simulada-teste"))
                .andRespond(withSuccess("{\"text\":\"Transcricao real simulada\"}", MediaType.APPLICATION_JSON));

        String texto = client.transcrever("bytes-mp3".getBytes(), "reuniao.mp3", "pt");

        assertEquals("Transcricao real simulada", texto);
        assertEquals("whisper-large-v3-turbo", client.modelo());
        server.verify();
    }

    @Test
    @DisplayName("GroqSpeechClient deve falhar com RestClientException quando GROQ_API_KEY estiver vazia")
    void deveFalharQuandoChaveGroqEstiverVazia() {
        GroqApiProperties props = new GroqApiProperties(
                "https://api.groq.com/openai/v1/audio/transcriptions",
                "   ",
                "whisper-large-v3-turbo",
                5000,
                30000
        );
        GroqSpeechClient client = new GroqSpeechClient(RestClient.builder().build(), props);

        RestClientException ex = assertThrows(
                RestClientException.class,
                () -> client.transcrever("bytes".getBytes(), "audio.mp3", "pt")
        );

        assertTrue(ex.getMessage().contains("GROQ_API_KEY"));
    }

    @Test
    @DisplayName("RI-004: GroqApiProperties deve rejeitar connectTimeoutMs ou readTimeoutMs menores ou iguais a zero")
    void deveRejeitarTimeoutsInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> new GroqApiProperties(
                "https://api.groq.com/openai/v1/audio/transcriptions", "", "whisper-large-v3-turbo", 0, 30000
        ));
        assertThrows(IllegalArgumentException.class, () -> new GroqApiProperties(
                "https://api.groq.com/openai/v1/audio/transcriptions", "", "whisper-large-v3-turbo", 5000, -1
        ));
    }

    @Test
    @DisplayName("RI-002: Nenhuma chave real da Groq pode estar hardcoded no codigo ou recursos")
    void naoDevePossuirChaveRealGroqHardcoded() throws IOException {
        Path raizSrc = Path.of("src");
        String prefixoRealGroq = "gsk" + "_";

        try (Stream<Path> caminhos = Files.walk(raizSrc)) {
            List<Path> arquivos = caminhos.filter(Files::isRegularFile).toList();
            assertFalse(arquivos.isEmpty());

            for (Path arquivo : arquivos) {
                String conteudo = Files.readString(arquivo);
                assertFalse(
                        conteudo.contains(prefixoRealGroq),
                        "Chave real da Groq detectada em " + arquivo + " (RI-002)."
                );
            }
        }
    }

    @Configuration
    @EnableConfigurationProperties(GroqApiProperties.class)
    static class TestPropertiesConfig {
    }
}
