package com.dio.designpatterns.spring;

import java.time.Instant;

/**
 * Resultado imutavel do processamento de pedido na camada Spring.
 */
public record ResultadoPedidoSpring(
        String canal,
        String destinatario,
        String item,
        String ambiente,
        String mensagemNotificacao,
        Instant processadoEm
) {
}
