package com.dio.designpatterns.spring;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Facade + Singleton gerenciado pelo Spring (@Service).
 * Recebe todas as implementacoes de NotificacaoStrategy via injecao de dependencia
 * no construtor e as indexa em um Map imutavel, respeitando o Open/Closed Principle
 * (sem if/else ou switch para selecao de canal).
 */
@Service
public class PedidoSpringFacade {

    private final Map<String, NotificacaoStrategy> estrategias;
    private final String ambiente;

    public PedidoSpringFacade(
            List<NotificacaoStrategy> estrategiasDisponiveis,
            @Value("${app.ambiente:PRODUCAO}") String ambiente
    ) {
        this.estrategias = estrategiasDisponiveis.stream()
                .collect(Collectors.toUnmodifiableMap(
                        estrategia -> estrategia.canal().trim().toUpperCase(Locale.ROOT),
                        Function.identity()
                ));
        this.ambiente = ambiente;
    }

    public ResultadoPedidoSpring processarPedido(String canal, String destinatario, String item) {
        String canalValidado = exigirTexto(canal, "canal").toUpperCase(Locale.ROOT);
        String destinatarioValidado = exigirTexto(destinatario, "destinatario");
        String itemValidado = exigirTexto(item, "item");

        NotificacaoStrategy estrategia = Optional.ofNullable(estrategias.get(canalValidado))
                .orElseThrow(() -> new IllegalArgumentException(
                        "Canal de notificacao invalido: '" + canal
                                + "'. Canais suportados: " + canaisDisponiveis()
                ));

        String mensagem = "[PEDIDOS-" + ambiente + "] Pedido confirmado para o item '" + itemValidado + "'.";
        String notificacao = estrategia.enviar(destinatarioValidado, mensagem);

        return new ResultadoPedidoSpring(
                canalValidado,
                destinatarioValidado,
                itemValidado,
                ambiente,
                notificacao,
                Instant.now()
        );
    }

    public Set<String> canaisDisponiveis() {
        return estrategias.keySet();
    }

    private String exigirTexto(String valor, String campo) {
        String texto = Objects.requireNonNullElse(valor, "").trim();
        return Optional.of(texto)
                .filter(t -> !t.isEmpty())
                .orElseThrow(() -> new IllegalArgumentException("O campo '" + campo + "' e obrigatorio."));
    }
}
