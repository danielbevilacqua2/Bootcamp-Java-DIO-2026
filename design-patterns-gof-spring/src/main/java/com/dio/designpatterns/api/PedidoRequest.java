package com.dio.designpatterns.api;

import jakarta.validation.constraints.NotBlank;

/**
 * Payload de entrada para criacao e notificacao de pedido.
 */
public record PedidoRequest(
        @NotBlank(message = "O campo 'canal' e obrigatorio.")
        String canal,

        @NotBlank(message = "O campo 'destinatario' e obrigatorio.")
        String destinatario,

        @NotBlank(message = "O campo 'item' e obrigatorio.")
        String item
) {
}
