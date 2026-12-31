package com.dio.designpatterns.spring;

import org.springframework.stereotype.Component;

/**
 * Estrategia Spring para notificacao via WhatsApp.
 * Adicionada sem modificar PedidoSpringFacade (Open/Closed Principle).
 */
@Component
public class WhatsAppSpringStrategy implements NotificacaoStrategy {

    @Override
    public String canal() {
        return "WHATSAPP";
    }

    @Override
    public String enviar(String destinatario, String mensagem) {
        return "WHATSAPP enviado para " + destinatario + ": " + mensagem;
    }
}
