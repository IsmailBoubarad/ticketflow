package com.ticketflow.bookingservice.controllers;

import com.ticketflow.bookingservice.dto.BookingRequest;
import com.ticketflow.bookingservice.dto.BookingResponse;
import com.ticketflow.bookingservice.service.BookingService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import com.ticketflow.bookingservice.dto.AvailabilityResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingRequest req,
                                           @AuthenticationPrincipal Jwt jwt) {
        BookingResponse created = BookingResponse.from(service.create(req, jwt.getSubject()));
        return ResponseEntity.created(URI.create("/api/bookings/" + created.id())).body(created);
    }

    @GetMapping
    List<BookingResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.findMine(jwt.getSubject()).stream().map(BookingResponse::from).toList();
    }

    @GetMapping("/{id}")
    BookingResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return BookingResponse.from(service.getMine(id, jwt.getSubject()));
    }

    @GetMapping("/events/{eventId}/availability")
    AvailabilityResponse availability(@PathVariable Long eventId) {
        return service.availability(eventId);
    }
}
