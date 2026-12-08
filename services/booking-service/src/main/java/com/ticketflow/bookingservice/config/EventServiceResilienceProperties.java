package com.ticketflow.bookingservice.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Thresholds of the event-service circuit breaker: ticketflow.resilience.event-service.* */
@ConfigurationProperties("ticketflow.resilience.event-service")
public record EventServiceResilienceProperties(
        int slidingWindowSize,
        int minimumNumberOfCalls,
        float failureRateThreshold,
        Duration waitInOpenState,
        int permittedCallsInHalfOpenState,
        Duration timeLimit) {
}
