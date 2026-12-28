package lab.student;

import io.github.resilience4j.circuitbreaker.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.time.Duration;
import java.util.*;

@RestController
@RequestMapping("/students")
public class CourseLookup {
    private final RestClient client;
    private final CircuitBreaker breaker;

    CourseLookup() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1500);
        factory.setReadTimeout(2000);
        client = RestClient.builder().requestFactory(factory)
            .baseUrl(System.getenv().getOrDefault("COURSE_URL", "http://localhost:8082")).build();
        var config = CircuitBreakerConfig.custom()
            .slidingWindowSize(2).minimumNumberOfCalls(2)
            .failureRateThreshold(50).waitDurationInOpenState(Duration.ofSeconds(5))
            .automaticTransitionFromOpenToHalfOpenEnabled(true)
            .permittedNumberOfCallsInHalfOpenState(1).build();
        breaker = CircuitBreaker.of("courseCatalog", config);
        breaker.getEventPublisher().onStateTransition(event ->
            System.out.println("Course circuit: " + event.getStateTransition()));
    }

    @GetMapping("/circuit")
    public Map<String,String> state() {
        return Map.of("state", breaker.getState().name());
    }

    @GetMapping("/courses")
    public Map<String,Object> catalog(@RequestHeader("Authorization") String token) {
        try {
            var courses = breaker.executeSupplier(() ->
                client.get().uri("/courses").header("Authorization", token).retrieve().body(List.class));
            return Map.of("courses", courses, "fallback", false, "state", breaker.getState());
        } catch (CallNotPermittedException | org.springframework.web.client.RestClientException ex) {
            return fallback();
        }
    }

    private Map<String,Object> fallback() {
        return Map.of("courses", List.of(), "fallback", true, "state", breaker.getState(),
            "message", "Course catalog temporarily unavailable. Please retry later.");
    }
}
