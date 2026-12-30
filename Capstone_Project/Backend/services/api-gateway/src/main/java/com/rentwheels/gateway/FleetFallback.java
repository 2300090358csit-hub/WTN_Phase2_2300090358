package com.rentwheels.gateway;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;

@RestController
public class FleetFallback {
    private final CircuitBreakerRegistry registry;

    public FleetFallback(CircuitBreakerRegistry registry) {
        this.registry = registry;
    }

    @RequestMapping("/fallback/fleet")
    public ResponseEntity<Map<String, Object>> unavailable() {
        return ResponseEntity.status(503).header("Retry-After", "10")
            .body(Map.of("success", false, "message", "Fleet temporarily unavailable. Try again shortly.",
                "circuit", registry.circuitBreaker("fleet").getState().name()));
    }
}
