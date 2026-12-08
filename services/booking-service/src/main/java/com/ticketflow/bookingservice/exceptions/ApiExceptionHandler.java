package com.ticketflow.bookingservice.exceptions;

import feign.FeignException;
import feign.RetryableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.util.concurrent.TimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Remote errors are never turned into a success (no fallback returning a fake event,
 * no booking confirmed during an outage):
 * <ul>
 *   <li>event-service answers 404 -> FeignException.NotFound -> 404 (kept as 404);</li>
 *   <li>connection refused / read timeout (RetryableException), circuit OPEN
 *       (CallNotPermittedException), time limit exceeded (TimeoutException) or no instance
 *       registered in Eureka (FeignException.ServiceUnavailable) -> 503;</li>
 *   <li>any other remote error -> 502.</li>
 * </ul>
 * Spring Cloud CircuitBreaker wraps errors in NoFallbackAvailableException; Spring MVC also
 * matches handlers against the CAUSE, so the handlers below still apply.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BookingNotFoundException.class)
    ProblemDetail handleBookingNotFound(BookingNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(FeignException.NotFound.class)
    ProblemDetail handleEventNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Event not found in event-service");
    }

    @ExceptionHandler({RetryableException.class, CallNotPermittedException.class,
            TimeoutException.class, FeignException.ServiceUnavailable.class})
    ProblemDetail handleUnavailable() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "event-service is unavailable, the booking was NOT created. Retry later.");
    }

    @ExceptionHandler(FeignException.class)
    ProblemDetail handleRemoteError(FeignException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "event-service call failed (status " + ex.status() + ")");
    }
}
