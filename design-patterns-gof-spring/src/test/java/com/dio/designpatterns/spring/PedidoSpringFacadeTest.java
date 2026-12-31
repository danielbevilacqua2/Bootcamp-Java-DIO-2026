package com.dio.designpatterns.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class PedidoSpringFacadeTest {

    @Autowired
    private PedidoSpringFacade pedidoSpringFacade;

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    @DisplayName("PedidoSpringFacade deve ser gerenciada como Singleton pelo Spring e encapsulada por Proxy AOP")
    void deveSerSingletonGerenciadoComProxyAop() {
        PedidoSpringFacade outraReferencia = applicationContext.getBean(PedidoSpringFacade.class);

        assertSame(pedidoSpringFacade, outraReferencia);
        assertTrue(AopUtils.isAopProxy(pedidoSpringFacade));
    }

    @ParameterizedTest
    @CsvSource({
            "EMAIL, ana@dio.com, Livro Clean Code, EMAIL enviado para ana@dio.com",
            "SMS, +5511988887777, Headset USB, SMS enviado para +5511988887777",
            "WHATSAPP, +5511977776666, Monitor Ultrawide, WHATSAPP enviado para +5511977776666",
            "whatsapp, +5511977776666, Teclado RGB, WHATSAPP enviado para +5511977776666"
    })
    @DisplayName("PedidoSpringFacade deve rotear todas as estrategias (EMAIL, SMS, WHATSAPP) e registrar log via AOP")
    void deveProcessarTodasAsEstrategiasEInterceptarViaAop(
            String canal,
            String destinatario,
            String item,
            String prefixoEsperado,
            CapturedOutput output
    ) {
        ResultadoPedidoSpring resultado = pedidoSpringFacade.processarPedido(canal, destinatario, item);

        assertNotNull(resultado);
        assertEquals(canal.toUpperCase(), resultado.canal());
        assertEquals(destinatario, resultado.destinatario());
        assertEquals(item, resultado.item());
        assertNotNull(resultado.processadoEm());
        assertTrue(resultado.mensagemNotificacao().startsWith(prefixoEsperado));
        assertTrue(output.getOut().contains("evento=execucao_facade"));
        assertTrue(output.getOut().contains("status=SUCESSO"));
        assertTrue(output.getOut().contains("duracaoMs="));
    }

    @Test
    @DisplayName("PedidoSpringFacade deve lancar IllegalArgumentException para canal inexistente e AOP registrar status ERRO")
    void deveFalharParaCanalInexistenteERegistrarErroNoAop(CapturedOutput output) {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoSpringFacade.processarPedido("TELEGRAM", "@usuario", "Mousepad")
        );

        assertTrue(ex.getMessage().contains("TELEGRAM"));
        assertTrue(output.getOut().contains("evento=execucao_facade"));
        assertTrue(output.getOut().contains("status=ERRO"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    @DisplayName("PedidoSpringFacade deve lancar IllegalArgumentException para campos obrigatorios nulos ou em branco")
    void deveValidarCamposObrigatoriosNaCamadaSpring(String valorInvalido) {
        assertThrows(IllegalArgumentException.class,
                () -> pedidoSpringFacade.processarPedido(valorInvalido, "ana@dio.com", "Mouse"));
        assertThrows(IllegalArgumentException.class,
                () -> pedidoSpringFacade.processarPedido("EMAIL", valorInvalido, "Mouse"));
        assertThrows(IllegalArgumentException.class,
                () -> pedidoSpringFacade.processarPedido("EMAIL", "ana@dio.com", valorInvalido));
    }

    @Test
    @DisplayName("RI-002: PedidoSpringFacade nao pode utilizar if/else ou switch para escolher estrategia")
    void naoDeveUsarCondicionaisIfElseOuSwitchNaFacadeSpring() throws IOException {
        Path arquivoFacade = Path.of("src", "main", "java", "com", "dio", "designpatterns", "spring", "PedidoSpringFacade.java");
        String codigoSemComentarios = Files.readString(arquivoFacade)
                .replaceAll("(?s)/\\*.*?\\*/", "")
                .replaceAll("//.*", "");

        Pattern condicionaisProibidas = Pattern.compile("\\b(if|else|switch)\\b");
        assertFalse(
                condicionaisProibidas.matcher(codigoSemComentarios).find(),
                "PedidoSpringFacade nao pode conter if/else ou switch (RI-002)."
        );
    }
}
