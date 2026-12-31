package com.dio.reconhecimentofala.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Provedor padrao offline (speech.provider=stub ou ausente).
 * Permite subir a API e testar uploads localmente sem nenhuma chave externa.
 */
@Component
@ConditionalOnProperty(name = "speech.provider", havingValue = "stub", matchIfMissing = true)
public class StubSpeechToTextClient implements SpeechToTextClient {

    private static final String MODELO_STUB = "stub-whisper-local";

    @Override
    public String transcrever(byte[] audioBytes, String nomeArquivo, String idioma) {
        return "[STUB] Transcricao simulada do arquivo '" + nomeArquivo
                + "' (" + audioBytes.length + " bytes, idioma=" + idioma + ").";
    }

    @Override
    public String modelo() {
        return MODELO_STUB;
    }
}
