package com.ticketflow.bookingservice.service;

import com.ticketflow.bookingservice.clients.EventClient;
import com.ticketflow.bookingservice.dto.BookingRequest;
import com.ticketflow.bookingservice.dto.EventResponse;
import com.ticketflow.bookingservice.entities.Booking;
import com.ticketflow.bookingservice.exceptions.BookingNotFoundException;
import com.ticketflow.bookingservice.repos.BookingRepo;
import com.ticketflow.bookingservice.dto.AvailabilityResponse;
import java.math.BigDecimal;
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

    public Booking create(BookingRequest req, String ownerSub) {
        EventResponse event = validateEvent(req.eventId());
        // Successful call: continue the booking with the real fields of EventResponse.
        BigDecimal unitPrice = event.price() == null ? BigDecimal.ZERO : event.price();
        return repo.save(new Booking(event.id(), event.title(), req.customerId(), req.quantity(),
                ownerSub, unitPrice.multiply(BigDecimal.valueOf(req.quantity()))));
    }

    public List<Booking> findMine(String ownerSub) {
        return repo.findByOwnerSub(ownerSub);
    }

    /** Someone else's booking answers 404, exactly like a booking that does not exist. */
    public Booking getMine(Long id, String ownerSub) {
        return repo.findByIdAndOwnerSub(id, ownerSub).orElseThrow(() -> new BookingNotFoundException(id));
    }

    public AvailabilityResponse availability(Long eventId) {
        EventResponse event = validateEvent(eventId);
        int held = Math.toIntExact(repo.heldSeats(eventId));
        return new AvailabilityResponse(event.id(), event.capacity(), held, Math.max(0, event.capacity() - held));
    }
}
