package com.dio.designpatterns.spring;

/**
 * Contrato Strategy gerenciado pelo container IoC do Spring.
 * Cada implementacao declara seu proprio identificador de canal,
 * permitindo extensao aberta (Open/Closed Principle) sem alterar a Facade.
 */
public interface NotificacaoStrategy {

    String canal();

    String enviar(String destinatario, String mensagem);
}
