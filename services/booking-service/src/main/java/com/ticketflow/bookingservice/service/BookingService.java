package com.ticketflow.bookingservice.service;

import com.ticketflow.bookingservice.clients.EventClient;
import com.ticketflow.bookingservice.dto.BookingRequest;
import com.ticketflow.bookingservice.dto.EventResponse;
import com.ticketflow.bookingservice.entities.Booking;
import com.ticketflow.bookingservice.exceptions.BookingNotFoundException;
import com.ticketflow.bookingservice.repos.BookingRepo;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BookingService {

    private final EventClient eventClient;
    private final BookingRepo repo;

    public BookingService(EventClient eventClient, BookingRepo repo) {
        this.eventClient = eventClient;
        this.repo = repo;
    }

    /**
     * Calls event-service BEFORE saving. If the event does not exist, Feign throws
     * FeignException.NotFound and nothing is saved.
     */
    public EventResponse validateEvent(Long eventId) {
        return eventClient.getById(eventId);
    }

    public Booking create(BookingRequest req) {
        EventResponse event = validateEvent(req.eventId());
        // Successful call: continue the booking with the real fields of EventResponse.
        return repo.save(new Booking(event.id(), event.title(), req.customerId(), req.quantity()));
    }

    public List<Booking> findAll() {
        return repo.findAll();
    }

    public Booking get(Long id) {
        return repo.findById(id).orElseThrow(() -> new BookingNotFoundException(id));
    }
}
