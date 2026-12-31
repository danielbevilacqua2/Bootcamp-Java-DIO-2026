package com.dio.reconhecimentofala;

import com.dio.reconhecimentofala.client.GroqApiProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(GroqApiProperties.class)
public class ReconhecimentoFalaApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReconhecimentoFalaApplication.class, args);
    }
}
