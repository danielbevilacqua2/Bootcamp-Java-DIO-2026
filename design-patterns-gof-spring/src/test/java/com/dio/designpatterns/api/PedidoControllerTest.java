package com.dio.designpatterns.api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PedidoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @CsvSource({
            "EMAIL, dev@dio.com, Curso Spring Boot 3.5",
            "SMS, +5511999991111, Mouse Ergonomico",
            "WHATSAPP, +5511988882222, Cadeira Gamer"
    })
    @DisplayName("POST /api/pedidos deve retornar HTTP 200 para canais EMAIL, SMS e WHATSAPP")
    void deveRetornarHttp200ParaCanaisValidos(String canal, String destinatario, String item) throws Exception {
        String payload = """
                {
                  "canal": "%s",
                  "destinatario": "%s",
                  "item": "%s"
                }
                """.formatted(canal, destinatario, item);

        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.canal").value(canal))
                .andExpect(jsonPath("$.destinatario").value(destinatario))
                .andExpect(jsonPath("$.item").value(item))
                .andExpect(jsonPath("$.ambiente").value("PRODUCAO"))
                .andExpect(jsonPath("$.mensagemNotificacao", containsString(canal + " enviado para " + destinatario)))
                .andExpect(jsonPath("$.processadoEm").isNotEmpty());
    }

    @Test
    @DisplayName("POST /api/pedidos deve retornar HTTP 400 (ProblemDetail) para canal inexistente sem stack trace")
    void deveRetornarHttp400ParaCanalInexistente() throws Exception {
        String payload = """
                {
                  "canal": "POMBO_CORREIO",
                  "destinatario": "dev@dio.com",
                  "item": "Livro GoF"
                }
                """;

        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Requisicao invalida"))
                .andExpect(jsonPath("$.detail", containsString("POMBO_CORREIO")))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/pedidos deve retornar HTTP 400 (ProblemDetail) para campos vazios")
    void deveRetornarHttp400ParaCamposVazios() throws Exception {
        String payload = """
                {
                  "canal": "",
                  "destinatario": "   ",
                  "item": ""
                }
                """;

        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Erro de validacao"))
                .andExpect(jsonPath("$.erros.canal").isNotEmpty())
                .andExpect(jsonPath("$.erros.destinatario").isNotEmpty())
                .andExpect(jsonPath("$.erros.item").isNotEmpty())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/pedidos deve retornar HTTP 400 (ProblemDetail) para campos nulos ou ausentes")
    void deveRetornarHttp400ParaCamposNulos() throws Exception {
        String payload = "{}";

        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Erro de validacao"))
                .andExpect(jsonPath("$.erros.canal").isNotEmpty())
                .andExpect(jsonPath("$.erros.destinatario").isNotEmpty())
                .andExpect(jsonPath("$.erros.item").isNotEmpty())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @DisplayName("RI-003: POST /api/pedidos deve retornar HTTP 400 (nunca 500) para JSON malformado sem stack trace")
    void deveRetornarHttp400ParaPayloadMalformado() throws Exception {
        String payloadMalformado = "{ \"canal\": \"EMAIL\", ";

        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadMalformado))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Payload malformado"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }
}
