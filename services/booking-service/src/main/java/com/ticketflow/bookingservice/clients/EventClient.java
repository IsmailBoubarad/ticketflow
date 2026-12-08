package com.ticketflow.bookingservice.clients;

import com.ticketflow.bookingservice.dto.EventResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Declarative HTTP client for event-service.
 * name = spring.application.name of event-service: Eureka + LoadBalancer resolve it.
 * url is EMPTY by default -> Eureka resolves the name. Set EVENT_SERVICE_URL only to
 * bypass Eureka locally (e.g. http://localhost:8082).
 * TP5: every call goes through the Resilience4J circuit breaker
 * (spring.cloud.openfeign.circuitbreaker.enabled=true).
 */
@FeignClient(name = "event-service", url = "${ticketflow.clients.event-service.url:}")
public interface EventClient {

    @GetMapping("/api/events/{id}")
    EventResponse getById(@PathVariable("id") Long id);
}
