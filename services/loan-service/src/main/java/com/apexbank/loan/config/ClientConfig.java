
package com.apexbank.loan.config;

import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;

import com.apexbank.loan.exception.LoanException;

@Configuration
public class ClientConfig {

    // Normal HTTP client for Eureka communication
    @Bean
    @Primary
    RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    // Load-balanced client for Customer Service
    @Bean
    @LoadBalanced
    RestClient.Builder customerRestClientBuilder() {

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);

        return RestClient.builder()
                .requestFactory(factory);
    }

    // Circuit Breaker configuration
    @Bean
    CircuitBreaker customerCircuitBreaker() {

        return CircuitBreaker.of(
                "customer-service",
                CircuitBreakerConfig.custom()
                        .slidingWindowSize(5)
                        .minimumNumberOfCalls(3)
                        .failureRateThreshold(50)
                        .waitDurationInOpenState(
                                Duration.ofSeconds(10))
                        .permittedNumberOfCallsInHalfOpenState(2)
                        .ignoreExceptions(LoanException.class)
                        .build()
        );
    }
}
