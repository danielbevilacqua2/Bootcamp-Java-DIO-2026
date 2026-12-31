package com.dio.designpatterns.gof;

/**
 * Contrato Strategy classico (GoF) em Java puro para envio de notificacoes.
 */
public interface NotificacaoGofStrategy {

    String enviar(String destinatario, String mensagem);
}
