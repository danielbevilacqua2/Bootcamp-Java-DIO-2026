package com.dio.designpatterns.gof;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Implementacao classica do padrao GoF Facade em Java puro.
 * Orquestra o Singleton de configuracao e um mapa de estrategias montado manualmente.
 */
public class PedidoGofFacade {

    private final ConfiguracaoGofSingleton configuracao;
    private final Map<String, NotificacaoGofStrategy> estrategias;

    public PedidoGofFacade() {
        this.configuracao = ConfiguracaoGofSingleton.getInstancia();
        Map<String, NotificacaoGofStrategy> mapaManual = new HashMap<>();
        mapaManual.put("EMAIL", new EmailGofStrategy());
        mapaManual.put("SMS", new SmsGofStrategy());
        this.estrategias = Collections.unmodifiableMap(mapaManual);
    }

    public ResultadoPedidoGof processarPedido(String canal, String destinatario, String item) {
        validarCampoObrigatorio(canal, "canal");
        validarCampoObrigatorio(destinatario, "destinatario");
        validarCampoObrigatorio(item, "item");

        String canalNormalizado = canal.trim().toUpperCase(Locale.ROOT);
        NotificacaoGofStrategy estrategia = estrategias.get(canalNormalizado);

        if (estrategia == null) {
            throw new IllegalArgumentException(
                    "Canal de notificacao nao suportado na camada GoF: " + canal
            );
        }

        String mensagem = configuracao.getPrefixoNotificacao()
                + " Pedido confirmado para o item '" + item.trim() + "'.";
        String notificacao = estrategia.enviar(destinatario.trim(), mensagem);

        return new ResultadoPedidoGof(
                canalNormalizado,
                destinatario.trim(),
                item.trim(),
                configuracao.getAmbiente(),
                notificacao
        );
    }

    private void validarCampoObrigatorio(String valor, String nomeCampo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("O campo '" + nomeCampo + "' e obrigatorio.");
        }
    }
}
