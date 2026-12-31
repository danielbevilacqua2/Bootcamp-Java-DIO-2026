package com.dio.designpatterns.gof;

/**
 * Implementacao concreta Strategy (GoF) para notificacao via SMS.
 */
public class SmsGofStrategy implements NotificacaoGofStrategy {

    @Override
    public String enviar(String destinatario, String mensagem) {
        return "SMS enviado para " + destinatario + ": " + mensagem;
    }
}
