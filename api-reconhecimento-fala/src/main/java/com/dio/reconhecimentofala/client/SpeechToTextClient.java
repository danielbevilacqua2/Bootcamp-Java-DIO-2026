package com.dio.reconhecimentofala.client;

/**
 * Contrato desacoplado de Speech-to-Text (Dependency Inversion Principle).
 * Permite alternar entre o modo offline (stub) e provedores reais (Groq Whisper)
 * sem impactar a regra de negocio ou a camada REST.
 */
public interface SpeechToTextClient {

    String transcrever(byte[] audioBytes, String nomeArquivo, String idioma);

    String modelo();
}
