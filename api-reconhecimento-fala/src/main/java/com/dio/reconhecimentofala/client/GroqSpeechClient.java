package com.dio.reconhecimentofala.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Integracao real com a API Speech-to-Text da Groq (whisper-large-v3-turbo)
 * ativada via speech.provider=groq.
 */
@Component
@ConditionalOnProperty(name = "speech.provider", havingValue = "groq")
public class GroqSpeechClient implements SpeechToTextClient {

    private final RestClient groqRestClient;
    private final GroqApiProperties properties;

    public GroqSpeechClient(RestClient groqRestClient, GroqApiProperties properties) {
        this.groqRestClient = groqRestClient;
        this.properties = properties;
    }

    @Override
    public String transcrever(byte[] audioBytes, String nomeArquivo, String idioma) {
        if (properties.key() == null || properties.key().isBlank()) {
            throw new RestClientException(
                    "Variavel de ambiente GROQ_API_KEY nao configurada para o provedor groq."
            );
        }

        ByteArrayResource recursoAudio = new ByteArrayResource(audioBytes) {
            @Override
            public String getFilename() {
                return nomeArquivo;
            }
        };

        MultiValueMap<String, Object> corpo = new LinkedMultiValueMap<>();
        corpo.add("file", recursoAudio);
        corpo.add("model", properties.model());
        corpo.add("language", idioma);

        GroqWhisperResponse resposta = groqRestClient.post()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.key().trim())
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(corpo)
                .retrieve()
                .body(GroqWhisperResponse.class);

        if (resposta == null || resposta.text() == null) {
            throw new RestClientException("Resposta vazia ou invalida retornada pela API da Groq.");
        }

        return resposta.text();
    }

    @Override
    public String modelo() {
        return properties.model();
    }
}
