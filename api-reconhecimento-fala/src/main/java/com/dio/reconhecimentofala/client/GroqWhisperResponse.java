package com.dio.reconhecimentofala.client;

/**
 * Mapeamento da resposta JSON do endpoint /openai/v1/audio/transcriptions da Groq.
 */
public record GroqWhisperResponse(String text) {
}
