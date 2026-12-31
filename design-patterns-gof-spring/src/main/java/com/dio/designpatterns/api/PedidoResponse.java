package com.dio.designpatterns.api;

import com.dio.designpatterns.spring.ResultadoPedidoSpring;
import java.time.Instant;

/**
 * Payload de resposta do processamento de pedido via API REST.
 */
public record PedidoResponse(
        String canal,
        String destinatario,
        String item,
        String ambiente,
        String mensagemNotificacao,
        Instant processadoEm
) {

    public static PedidoResponse de(ResultadoPedidoSpring resultado) {
        return new PedidoResponse(
                resultado.canal(),
                resultado.destinatario(),
                resultado.item(),
                resultado.ambiente(),
                resultado.mensagemNotificacao(),
                resultado.processadoEm()
        );
    }
}
