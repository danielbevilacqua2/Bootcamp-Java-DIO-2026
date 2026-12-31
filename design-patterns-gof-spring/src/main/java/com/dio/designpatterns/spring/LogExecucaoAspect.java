package com.dio.designpatterns.spring;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Proxy / Decorator via Spring AOP.
 * Intercepta execucoes de PedidoSpringFacade para registrar o tempo de execucao
 * em log estruturado (SLF4J) sem acoplar preocupacoes transversais a regra de negocio.
 */
@Aspect
@Component
public class LogExecucaoAspect {

    private static final Logger log = LoggerFactory.getLogger(LogExecucaoAspect.class);

    @Around("execution(* com.dio.designpatterns.spring.PedidoSpringFacade.*(..))")
    public Object registrarTempoExecucao(ProceedingJoinPoint joinPoint) throws Throwable {
        long inicioNanos = System.nanoTime();
        String metodo = joinPoint.getSignature().toShortString();
        String status = "SUCESSO";

        try {
            return joinPoint.proceed();
        } catch (Throwable erro) {
            status = "ERRO";
            throw erro;
        } finally {
            long duracaoMs = (System.nanoTime() - inicioNanos) / 1_000_000L;
            log.info(
                    "evento=execucao_facade metodo={} status={} duracaoMs={}",
                    metodo,
                    status,
                    duracaoMs
            );
        }
    }
}
