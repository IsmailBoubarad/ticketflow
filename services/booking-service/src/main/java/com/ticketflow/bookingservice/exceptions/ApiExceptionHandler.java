package com.ticketflow.bookingservice.exceptions;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Remote errors are never turned into a success:
 * - event-service answers 404 -> Feign throws FeignException.NotFound -> booking-service answers 404;
 * - any other remote failure -> 502 Bad Gateway (the dependency failed, not the client).
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BookingNotFoundException.class)
    ProblemDetail handleBookingNotFound(BookingNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(FeignException.NotFound.class)
    ProblemDetail handleEventNotFound(FeignException.NotFound ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Event not found in event-service");
    }

    @ExceptionHandler(FeignException.class)
    ProblemDetail handleRemoteError(FeignException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "event-service call failed (status " + ex.status() + ")");
    }
}
