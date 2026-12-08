package com.ticketflow.bookingservice.config;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig.SlidingWindowType;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Resilience4J circuit breaker around EventClient.
 *
 * <ul>
 *   <li>CLOSED: calls go through, failures are counted in a sliding window of N calls.</li>
 *   <li>OPEN: calls are rejected immediately (CallNotPermittedException), no network call.</li>
 *   <li>HALF_OPEN: after waitInOpenState, a few test calls decide whether to close or reopen.</li>
 * </ul>
 *
 * 404 and 400 from event-service are IGNORED: they are neither a failure nor a success
 * (an unknown event does not mean event-service is down). Connection refused, timeouts
 * and 5xx are counted as failures.
 */
@Configuration
@EnableConfigurationProperties(EventServiceResilienceProperties.class)
public class EventServiceCircuitBreakerConfig {

    /** Group name (= Feign client name) and instance name generated for EventClient#getById(Long). */
    public static final String GROUP = "event-service";
    public static final String INSTANCE = "EventClientgetByIdLong";

    @Bean
    Customizer<Resilience4JCircuitBreakerFactory> eventServiceCircuitBreaker(EventServiceResilienceProperties p) {
        CircuitBreakerConfig circuitBreaker = CircuitBreakerConfig.custom()
                .slidingWindowType(SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(p.slidingWindowSize())
                .minimumNumberOfCalls(p.minimumNumberOfCalls())
                .failureRateThreshold(p.failureRateThreshold())
                .waitDurationInOpenState(p.waitInOpenState())
                .permittedNumberOfCallsInHalfOpenState(p.permittedCallsInHalfOpenState())
                .ignoreExceptions(FeignException.NotFound.class, FeignException.BadRequest.class)
                .build();

        TimeLimiterConfig timeLimiter = TimeLimiterConfig.custom()
                .timeoutDuration(p.timeLimit())
                .build();

        // Same settings for the group and for the generated instance name.
        return factory -> factory.configure(builder -> builder
                        .circuitBreakerConfig(circuitBreaker)
                        .timeLimiterConfig(timeLimiter),
                GROUP, INSTANCE);
    }
}
