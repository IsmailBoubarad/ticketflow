package com.ticketflow.eventservice.service;

import com.ticketflow.eventservice.dto.EventRequest;
import com.ticketflow.eventservice.entities.Event;
import com.ticketflow.eventservice.entities.EventStatus;
import com.ticketflow.eventservice.exceptions.EventNotFoundException;
import com.ticketflow.eventservice.repos.EventRepo;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EventService {

    private final EventRepo repo;

    public EventService(EventRepo repo) {
        this.repo = repo;
    }

    /** The public API only shows published events. */
    public List<Event> findAll() {
        return repo.findByStatus(EventStatus.PUBLISHED);
    }

    public Event get(Long id) {
        return repo.findByIdAndStatus(id, EventStatus.PUBLISHED).orElseThrow(() -> new EventNotFoundException(id));
    }

    @Transactional
    public Event create(EventRequest req) {
        return repo.save(new Event(req.title(), req.venue(), req.date(), req.capacity(),
                req.description(), req.price(), req.status()));
    }
}
