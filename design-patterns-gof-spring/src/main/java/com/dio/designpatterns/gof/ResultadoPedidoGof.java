package com.dio.designpatterns.gof;

/**
 * Resultado imutavel do processamento de pedido na camada GoF pura.
 */
public record ResultadoPedidoGof(
        String canal,
        String destinatario,
        String item,
        String ambiente,
        String mensagemNotificacao
) {
}
