package com.dio.designpatterns.spring;

import org.springframework.stereotype.Component;

/**
 * Estrategia Spring para notificacao via E-mail.
 */
@Component
public class EmailSpringStrategy implements NotificacaoStrategy {

    @Override
    public String canal() {
        return "EMAIL";
    }

    @Override
    public String enviar(String destinatario, String mensagem) {
        return "EMAIL enviado para " + destinatario + ": " + mensagem;
    }
}
