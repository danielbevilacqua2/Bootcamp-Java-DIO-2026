package com.dio.reconhecimentofala.api;

import com.dio.reconhecimentofala.service.TranscricaoService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Controlador REST fino para transcricao de audio em texto (Speech-to-Text).
 */
@RestController
@RequestMapping("/api/transcricao")
public class TranscricaoController {

    private final TranscricaoService transcricaoService;

    public TranscricaoController(TranscricaoService transcricaoService) {
        this.transcricaoService = transcricaoService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TranscricaoResponse> transcrever(
            @RequestParam("audio") MultipartFile audio,
            @RequestParam(value = "idioma", defaultValue = "pt") String idioma
    ) {
        return ResponseEntity.ok(transcricaoService.transcrever(audio, idioma));
    }
}
