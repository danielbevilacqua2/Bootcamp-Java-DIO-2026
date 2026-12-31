package com.dio.designpatterns.gof;

/**
 * Implementacao classica do padrao GoF Singleton (thread-safe)
 * utilizando Double-Checked Locking (volatile + synchronized).
 * Sem qualquer acoplamento com o Spring Framework.
 */
public final class ConfiguracaoGofSingleton {

    private static volatile ConfiguracaoGofSingleton instancia;

    private final String ambiente;
    private final String prefixoNotificacao;

    private ConfiguracaoGofSingleton() {
        this.ambiente = System.getProperty("app.gof.ambiente", "PRODUCAO");
        this.prefixoNotificacao = "[PEDIDOS-" + this.ambiente + "]";
    }

    public static ConfiguracaoGofSingleton getInstancia() {
        ConfiguracaoGofSingleton resultado = instancia;
        if (resultado == null) {
            synchronized (ConfiguracaoGofSingleton.class) {
                resultado = instancia;
                if (resultado == null) {
                    resultado = new ConfiguracaoGofSingleton();
                    instancia = resultado;
                }
            }
        }
        return resultado;
    }

    public String getAmbiente() {
        return ambiente;
    }

    public String getPrefixoNotificacao() {
        return prefixoNotificacao;
    }
}
