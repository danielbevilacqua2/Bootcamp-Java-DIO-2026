package com.dio.reconhecimentofala.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriedades tipadas da integracao com a API Speech-to-Text da Groq.
 * Valida timeouts obrigatorios (> 0) na inicializacao (RI-004).
 */
@ConfigurationProperties(prefix = "groq.api")
public record GroqApiProperties(
        String url,
        String key,
        String model,
        long connectTimeoutMs,
        long readTimeoutMs
) {

    public GroqApiProperties {
        if (connectTimeoutMs <= 0) {
            throw new IllegalArgumentException("groq.api.connect-timeout-ms deve ser maior que zero (RI-004).");
        }
        if (readTimeoutMs <= 0) {
            throw new IllegalArgumentException("groq.api.read-timeout-ms deve ser maior que zero (RI-004).");
        }
    }
}
