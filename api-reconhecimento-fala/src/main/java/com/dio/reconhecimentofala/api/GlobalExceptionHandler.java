package com.dio.reconhecimentofala.api;

import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpTimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * Tratamento global de erros no padrao RFC 7807 (ProblemDetail),
 * sem jamais expor stack trace ao cliente (RI-003).
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail tratarArgumentoInvalido(IllegalArgumentException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                ex.getMessage()
        );
        problem.setTitle("Arquivo de audio invalido");
        problem.setType(URI.create("https://api.dio.com/erros/audio-invalido"));
        return problem;
    }

    @ExceptionHandler({MissingServletRequestPartException.class, MissingServletRequestParameterException.class})
    public ProblemDetail tratarParteObrigatoriaAusente(Exception ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "O campo obrigatorio 'audio' (multipart/form-data) nao foi enviado."
        );
        problem.setTitle("Parametro obrigatorio ausente");
        problem.setType(URI.create("https://api.dio.com/erros/parametro-ausente"));
        return problem;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail tratarArquivoMuitoGrande(MaxUploadSizeExceededException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONTENT_TOO_LARGE,
                "O arquivo de audio excede o limite maximo permitido de 25MB."
        );
        problem.setTitle("Arquivo excede o limite permitido");
        problem.setType(URI.create("https://api.dio.com/erros/arquivo-muito-grande"));
        return problem;
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ProblemDetail tratarErroAcessoExterno(ResourceAccessException ex) {
        if (possuiCausaTimeout(ex)) {
            log.warn("evento=timeout_provedor_speech mensagem={}", ex.getMessage());
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "Tempo limite excedido ao aguardar resposta do servico externo de transcricao."
            );
            problem.setTitle("Timeout no servico de transcricao");
            problem.setType(URI.create("https://api.dio.com/erros/gateway-timeout"));
            return problem;
        }
        return criarBadGateway(ex);
    }

    @ExceptionHandler(RestClientException.class)
    public ProblemDetail tratarErroProvedorExterno(RestClientException ex) {
        return criarBadGateway(ex);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail tratarErroInesperado(Exception ex) {
        log.error("evento=erro_nao_tratado mensagem={}", ex.getMessage(), ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro interno ao processar a transcricao."
        );
        problem.setTitle("Erro interno");
        problem.setType(URI.create("https://api.dio.com/erros/erro-interno"));
        return problem;
    }

    private ProblemDetail criarBadGateway(RestClientException ex) {
        log.warn("evento=falha_provedor_speech mensagem={}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Falha ao comunicar com o servico externo de transcricao."
        );
        problem.setTitle("Falha no servico de transcricao");
        problem.setType(URI.create("https://api.dio.com/erros/bad-gateway"));
        return problem;
    }

    private boolean possuiCausaTimeout(Throwable throwable) {
        Throwable atual = throwable;
        while (atual != null) {
            if (atual instanceof SocketTimeoutException || atual instanceof HttpTimeoutException) {
                return true;
            }
            atual = atual.getCause();
        }
        return false;
    }
}
