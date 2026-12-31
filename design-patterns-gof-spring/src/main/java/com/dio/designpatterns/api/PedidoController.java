package com.dio.designpatterns.api;

import com.dio.designpatterns.spring.PedidoSpringFacade;
import com.dio.designpatterns.spring.ResultadoPedidoSpring;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST fino que delega integralmente o processamento para PedidoSpringFacade.
 */
@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoSpringFacade pedidoSpringFacade;

    public PedidoController(PedidoSpringFacade pedidoSpringFacade) {
        this.pedidoSpringFacade = pedidoSpringFacade;
    }

    @PostMapping
    public ResponseEntity<PedidoResponse> processarPedido(@Valid @RequestBody PedidoRequest request) {
        ResultadoPedidoSpring resultado = pedidoSpringFacade.processarPedido(
                request.canal(),
                request.destinatario(),
                request.item()
        );
        return ResponseEntity.ok(PedidoResponse.de(resultado));
    }
}
