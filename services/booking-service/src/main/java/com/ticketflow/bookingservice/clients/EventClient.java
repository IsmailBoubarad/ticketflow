package com.ticketflow.bookingservice.clients;

import com.ticketflow.bookingservice.dto.EventResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Declarative HTTP client for event-service.
 * name = spring.application.name of event-service: Eureka + LoadBalancer resolve it.
 * No "url" attribute: it would bypass service discovery.
 */
@FeignClient(name = "event-service")
public interface EventClient {

    @GetMapping("/api/events/{id}")
    EventResponse getById(@PathVariable("id") Long id);
}
