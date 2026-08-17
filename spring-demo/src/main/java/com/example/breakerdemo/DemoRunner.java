package com.example.breakerdemo;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Drives the demo, mirroring the original Demo.java's for-loop.
 *
 * The difference from the plain-Java version: here nobody calls a `call()`
 * method with (operation, fallback) suppliers. We just call
 * remoteService.riskyCall() directly - Spring's proxy intercepts that call,
 * decides CLOSED/OPEN/HALF_OPEN, runs the fallback if needed, and hands back
 * a plain String either way. riskyCall() from the outside NEVER throws.
 */
@Component
public class DemoRunner implements CommandLineRunner {

    private final com.example.breakerdemo.RemoteService remoteService;
    private final CircuitBreakerRegistry registry;

    public DemoRunner(com.example.breakerdemo.RemoteService remoteService, CircuitBreakerRegistry registry) {
        this.remoteService = remoteService;
        this.registry = registry;
    }

    @Override
    public void run(String... args) throws Exception {
        CircuitBreaker breaker = registry.circuitBreaker("remoteService");

        // These events fire from *inside* Resilience4j's internal state
        // machine - this is the annotation-based equivalent of the manual
        // "state = State.OPEN" lines in the plain-Java CircuitBreaker.java.
        // Put breakpoints inside these lambdas to watch transitions happen
        // in real time, independently of the printf below.
        breaker.getEventPublisher()
                .onStateTransition(e -> System.out.println(">>> STATE TRANSITION: " + e.getStateTransition()))
                .onCallNotPermitted(e -> System.out.println(">>> CALL BLOCKED (breaker OPEN) - fallback runs, riskyCall() body does NOT execute"))
                .onError(e -> System.out.println(">>> CALL FAILED: " + e.getThrowable().getMessage()))
                .onSuccess(e -> System.out.println(">>> CALL SUCCEEDED"));

        for (int i = 0; i < 15; i++) {
            String result = remoteService.riskyCall();
            System.out.printf("Call %d -> %s (state=%s)%n", i, result, breaker.getState());
            Thread.sleep(1000);
        }
    }
}
