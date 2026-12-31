package com.dio.reconhecimentofala.api;

/**
 * Resposta estruturada da transcricao de audio para texto.
 */
public record TranscricaoResponse(
        String texto,
        String modelo,
        String idioma,
        long tempoProcessamentoMs
) {
}
