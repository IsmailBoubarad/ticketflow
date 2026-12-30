package com.ticketflow.bookingservice;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** TP5 exercise, automated: 404s are ignored, then an outage opens the circuit. */
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@DirtiesContext
class CircuitBreakerTest {

    static final FakeEventService EVENTS;

    static {
        try {
            EVENTS = new FakeEventService();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void eventServiceInstance(DynamicPropertyRegistry r) {
        r.add("spring.cloud.discovery.client.simple.instances.event-service[0].uri", EVENTS::url);
    }

    @AfterAll
    static void stop() {
        EVENTS.stop();
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    CircuitBreakerRegistry registry;

    private int book(long eventId) throws Exception {
        return mvc.perform(post("/api/bookings").with(jwt().jwt(j -> j.subject("salma"))).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\":" + eventId + ",\"customerId\":1,\"quantity\":1}"))
                .andReturn().getResponse().getStatus();
    }

    private CircuitBreaker breaker() {
        return registry.getAllCircuitBreakers().stream()
                .filter(cb -> cb.getName().contains("EventClient") || cb.getName().equals("event-service"))
                .findFirst().orElseThrow();
    }

    @Test
    void notFoundIsIgnoredThenOutageOpensTheCircuit() throws Exception {
        // 1) five 404s: ignored by the breaker, still 404 for the client
        for (int i = 0; i < 5; i++) {
            assertThat(book(999)).isEqualTo(404);
        }
        assertThat(breaker().getState()).isEqualTo(CircuitBreaker.State.CLOSED);

        // 2) an existing event still reaches event-service
        int hitsBefore = EVENTS.hits.get();
        mvc.perform(post("/api/bookings").with(jwt().jwt(j -> j.subject("salma"))).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\":1,\"customerId\":1,\"quantity\":1}"))
                .andExpect(status().isCreated());
        assertThat(EVENTS.hits.get()).isEqualTo(hitsBefore + 1);

        // 3) event-service stops: 10 sequential bookings
        EVENTS.stop();
        int[] statuses = new int[10];
        for (int i = 0; i < 10; i++) {
            statuses[i] = book(1);
            System.out.printf("Réservation %02d — HTTP %d — %s%n", i + 1, statuses[i], breaker().getState());
        }

        // never a confirmed booking during the outage
        assertThat(statuses).containsOnly(503);
        assertThat(breaker().getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(breaker().getMetrics().getNumberOfNotPermittedCalls()).isGreaterThan(0);
    }
}
