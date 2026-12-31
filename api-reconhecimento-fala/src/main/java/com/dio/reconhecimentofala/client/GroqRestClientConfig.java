package com.dio.reconhecimentofala.client;

import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Configuracao do RestClient nativo com connect e read timeouts obrigatorios (RI-004).
 */
@Configuration
@ConditionalOnProperty(name = "speech.provider", havingValue = "groq")
public class GroqRestClientConfig {

    @Bean
    public ClientHttpRequestFactory groqClientHttpRequestFactory(GroqApiProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(properties.connectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));
        return factory;
    }

    @Bean
    public RestClient groqRestClient(
            GroqApiProperties properties,
            ClientHttpRequestFactory groqClientHttpRequestFactory
    ) {
        return RestClient.builder()
                .baseUrl(properties.url())
                .requestFactory(groqClientHttpRequestFactory)
                .build();
    }
}
