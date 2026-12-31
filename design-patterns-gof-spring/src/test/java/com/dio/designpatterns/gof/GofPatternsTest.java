package com.dio.designpatterns.gof;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class GofPatternsTest {

    @Test
    @DisplayName("Singleton GoF deve retornar sempre a mesma instancia (assertSame)")
    void deveGarantirUnicidadeDoSingleton() {
        ConfiguracaoGofSingleton instancia1 = ConfiguracaoGofSingleton.getInstancia();
        ConfiguracaoGofSingleton instancia2 = ConfiguracaoGofSingleton.getInstancia();

        assertNotNull(instancia1);
        assertSame(instancia1, instancia2);
        assertEquals("PRODUCAO", instancia1.getAmbiente());
        assertEquals("[PEDIDOS-PRODUCAO]", instancia1.getPrefixoNotificacao());
    }

    @Test
    @DisplayName("Singleton GoF deve ser thread-safe sob acesso concorrente")
    void deveGarantirSingletonThreadSafe() throws Exception {
        int totalThreads = 16;
        CountDownLatch latch = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(totalThreads)) {
            List<Callable<ConfiguracaoGofSingleton>> tarefas = new ArrayList<>();
            for (int i = 0; i < totalThreads; i++) {
                tarefas.add(() -> {
                    latch.await();
                    return ConfiguracaoGofSingleton.getInstancia();
                });
            }

            List<Future<ConfiguracaoGofSingleton>> futuros = new ArrayList<>();
            for (Callable<ConfiguracaoGofSingleton> tarefa : tarefas) {
                futuros.add(executor.submit(tarefa));
            }
            latch.countDown();

            ConfiguracaoGofSingleton referencia = futuros.getFirst().get();
            for (Future<ConfiguracaoGofSingleton> futuro : futuros) {
                assertSame(referencia, futuro.get());
            }
        }
    }

    @Test
    @DisplayName("Facade GoF deve processar pedido via EMAIL corretamente")
    void deveProcessarPedidoEmailNaCamadaGof() {
        PedidoGofFacade facade = new PedidoGofFacade();

        ResultadoPedidoGof resultado = facade.processarPedido("EMAIL", "cliente@dio.com", "Notebook Java 25");

        assertEquals("EMAIL", resultado.canal());
        assertEquals("cliente@dio.com", resultado.destinatario());
        assertEquals("Notebook Java 25", resultado.item());
        assertEquals("PRODUCAO", resultado.ambiente());
        assertTrue(resultado.mensagemNotificacao().contains("EMAIL enviado para cliente@dio.com"));
        assertTrue(resultado.mensagemNotificacao().contains("Notebook Java 25"));
    }

    @Test
    @DisplayName("Facade GoF deve processar pedido via SMS corretamente (case-insensitive)")
    void deveProcessarPedidoSmsNaCamadaGof() {
        PedidoGofFacade facade = new PedidoGofFacade();

        ResultadoPedidoGof resultado = facade.processarPedido("sms", "+5511999990000", "Teclado Mecanico");

        assertEquals("SMS", resultado.canal());
        assertTrue(resultado.mensagemNotificacao().contains("SMS enviado para +5511999990000"));
        assertTrue(resultado.mensagemNotificacao().contains("Teclado Mecanico"));
    }

    @Test
    @DisplayName("Facade GoF deve lancar IllegalArgumentException para canal inexistente")
    void deveFalharParaCanalInexistenteNaCamadaGof() {
        PedidoGofFacade facade = new PedidoGofFacade();

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> facade.processarPedido("WHATSAPP", "+5511999990000", "Monitor 4K")
        );

        assertTrue(ex.getMessage().contains("WHATSAPP"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    @DisplayName("Facade GoF deve lancar IllegalArgumentException para campos obrigatorios em branco ou nulos")
    void deveValidarCamposObrigatoriosNaCamadaGof(String valorInvalido) {
        PedidoGofFacade facade = new PedidoGofFacade();

        assertThrows(IllegalArgumentException.class,
                () -> facade.processarPedido(valorInvalido, "cliente@dio.com", "Mouse"));
        assertThrows(IllegalArgumentException.class,
                () -> facade.processarPedido("EMAIL", valorInvalido, "Mouse"));
        assertThrows(IllegalArgumentException.class,
                () -> facade.processarPedido("EMAIL", "cliente@dio.com", valorInvalido));
    }

    @Test
    @DisplayName("RI-001: Nenhuma classe do pacote gof pode importar org.springframework")
    void naoDevePossuirImportsSpringNoPacoteGof() throws IOException {
        Path diretorioGof = Path.of("src", "main", "java", "com", "dio", "designpatterns", "gof");
        assertTrue(Files.isDirectory(diretorioGof));

        try (Stream<Path> arquivos = Files.list(diretorioGof)) {
            List<Path> arquivosJava = arquivos.filter(p -> p.toString().endsWith(".java")).toList();
            assertFalse(arquivosJava.isEmpty());

            for (Path arquivo : arquivosJava) {
                String conteudo = Files.readString(arquivo);
                assertFalse(
                        conteudo.contains("org.springframework"),
                        "A classe " + arquivo.getFileName() + " nao pode importar pacotes Spring (RI-001)."
                );
            }
        }
    }
}
