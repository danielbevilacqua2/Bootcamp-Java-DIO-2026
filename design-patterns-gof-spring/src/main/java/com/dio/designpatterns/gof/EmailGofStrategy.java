package com.dio.designpatterns.gof;

/**
 * Implementacao concreta Strategy (GoF) para notificacao via E-mail.
 */
public class EmailGofStrategy implements NotificacaoGofStrategy {

    @Override
    public String enviar(String destinatario, String mensagem) {
        return "EMAIL enviado para " + destinatario + ": " + mensagem;
    }
}
