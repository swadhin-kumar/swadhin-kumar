package com.example.breakerdemo;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;

/**
 * Same flaky call as the plain-Java RemoteService.java, but here the breaker
 * logic is NOT written by hand. Spring wraps this bean in a dynamic proxy
 * because of @CircuitBreaker. Every call to riskyCall() from outside this
 * class actually goes through that proxy first, not directly to this method.
 *
 * Put a breakpoint on line "if (Math.random() < 0.7)" and another inside
 * fallback() below - stepping through both, call by call, is the clearest
 * way to see the flow.
 */
@Service
public class RemoteService {

    // "remoteService" here must match the instance name under
    // resilience4j.circuitbreaker.instances in application.yml.
    @CircuitBreaker(name = "remoteService", fallbackMethod = "fallback")
    public String riskyCall() {
        if (Math.random() < 0.7) {
            throw new RuntimeException("Service unavailable");
        }
        return "Success response";
    }

    // Fallback signature rule: same parameter list as the guarded method,
    // plus one extra Throwable/Exception parameter, and the same return type.
    // The proxy calls this automatically whenever riskyCall() throws, OR
    // whenever the breaker is OPEN and the call is blocked before it even runs
    // (in that case the exception injected here is CallNotPermittedException).
    private String fallback(Exception e) {
        return "Fallback response (cause: " + e.getClass().getSimpleName() + ": " + e.getMessage() + ")";
    }
}
