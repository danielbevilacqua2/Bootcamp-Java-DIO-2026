package com.dio.designpatterns.spring;

import org.springframework.stereotype.Component;

/**
 * Estrategia Spring para notificacao via SMS.
 */
@Component
public class SmsSpringStrategy implements NotificacaoStrategy {

    @Override
    public String canal() {
        return "SMS";
    }

    @Override
    public String enviar(String destinatario, String mensagem) {
        return "SMS enviado para " + destinatario + ": " + mensagem;
    }
}
