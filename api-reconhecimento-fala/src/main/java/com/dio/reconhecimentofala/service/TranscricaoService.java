package com.dio.reconhecimentofala.service;

import com.dio.reconhecimentofala.api.TranscricaoResponse;
import com.dio.reconhecimentofala.client.SpeechToTextClient;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Camada de servico responsavel pela validacao rigorosa de borda do arquivo de audio,
 * medicao de latencia e delegacao desacoplada ao SpeechToTextClient.
 */
@Service
public class TranscricaoService {

    private static final String IDIOMA_PADRAO = "pt";
    private static final Set<String> EXTENSOES_PERMITIDAS = Set.of("mp3", "wav", "ogg", "m4a", "webm");

    private final SpeechToTextClient speechToTextClient;

    public TranscricaoService(SpeechToTextClient speechToTextClient) {
        this.speechToTextClient = speechToTextClient;
    }

    public TranscricaoResponse transcrever(MultipartFile audio, String idioma) {
        validarArquivo(audio);

        String nomeArquivo = audio.getOriginalFilename().trim();
        String idiomaNormalizado = normalizarIdioma(idioma);
        byte[] audioBytes = extrairBytes(audio);

        long inicioNanos = System.nanoTime();
        String textoTranscrito = speechToTextClient.transcrever(audioBytes, nomeArquivo, idiomaNormalizado);
        long duracaoMs = (System.nanoTime() - inicioNanos) / 1_000_000L;

        return new TranscricaoResponse(
                textoTranscrito,
                speechToTextClient.modelo(),
                idiomaNormalizado,
                duracaoMs
        );
    }

    private void validarArquivo(MultipartFile audio) {
        if (audio == null || audio.isEmpty()) {
            throw new IllegalArgumentException(
                    "Arquivo de audio obrigatorio e nao pode estar vazio (0 bytes)."
            );
        }

        String nomeOriginal = audio.getOriginalFilename();
        if (nomeOriginal == null || nomeOriginal.isBlank()) {
            throw new IllegalArgumentException(
                    "Nome do arquivo de audio e obrigatorio e deve possuir extensao valida."
            );
        }

        String nomeLimpo = nomeOriginal.trim();
        int ultimoPonto = nomeLimpo.lastIndexOf('.');
        if (ultimoPonto <= 0 || ultimoPonto == nomeLimpo.length() - 1) {
            throw new IllegalArgumentException(
                    "Arquivo de audio sem extensao valida: '" + nomeLimpo + "'."
            );
        }

        String extensao = nomeLimpo.substring(ultimoPonto + 1).toLowerCase(Locale.ROOT);
        if (!EXTENSOES_PERMITIDAS.contains(extensao)) {
            throw new IllegalArgumentException(
                    "Extensao de audio nao suportada: '." + extensao
                            + "'. Extensoes permitidas: mp3, wav, ogg, m4a, webm."
            );
        }
    }

    private String normalizarIdioma(String idioma) {
        if (idioma == null || idioma.isBlank()) {
            return IDIOMA_PADRAO;
        }
        return idioma.trim().toLowerCase(Locale.ROOT);
    }

    private byte[] extrairBytes(MultipartFile audio) {
        try {
            return audio.getBytes();
        } catch (IOException ex) {
            throw new IllegalArgumentException("Nao foi possivel ler o conteudo do arquivo de audio.", ex);
        }
    }
}
