package com.ticketflow.assistant.security;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Au plus N questions par minute et par utilisateur : chaque question coûte de l'argent et du temps de calcul. */
@Component
public class RateLimiter {

    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public static class TooManyRequestsException extends RuntimeException {
        public TooManyRequestsException() {
            super("Trop de questions, réessayez dans une minute");
        }
    }

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);

    private final Map<String, Deque<Instant>> hits = new ConcurrentHashMap<>();
    private final int max;
    private final Clock clock;

    RateLimiter(@Value("${ticketflow.assistant.requests-per-minute:10}") int max, Clock clock) {
        this.max = max;
        this.clock = clock;
    }

    /** Lève TooManyRequestsException (HTTP 429) quand l'utilisateur dépasse sa limite. */
    public void check(String user) {
        Instant now = clock.instant();
        Instant windowStart = now.minusSeconds(60);
        Deque<Instant> recent = hits.computeIfAbsent(user, k -> new ArrayDeque<>());
        synchronized (recent) {
            while (!recent.isEmpty() && recent.peekFirst().isBefore(windowStart)) {
                recent.pollFirst();
            }
            if (recent.size() >= max) {
                log.warn("429 rate limit reached sub={}", user);
                throw new TooManyRequestsException();
            }
            recent.addLast(now);
        }
    }
}
