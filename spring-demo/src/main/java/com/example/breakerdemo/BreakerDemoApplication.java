package com.example.breakerdemo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point. @SpringBootApplication triggers component scanning + auto-configuration,
 * which is what discovers RemoteService, wraps it in a proxy because of @CircuitBreaker,
 * and builds the CircuitBreakerRegistry from src/main/resources/application.yml.
 */
@SpringBootApplication
public class BreakerDemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(BreakerDemoApplication.class, args);
    }
}
