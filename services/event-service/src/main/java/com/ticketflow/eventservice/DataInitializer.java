package com.ticketflow.eventservice;

import com.ticketflow.eventservice.entities.Event;
import com.ticketflow.eventservice.repos.EventRepo;
import java.time.LocalDateTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Seeds two demo events so GET /api/events/1 works right after startup. */
@Component
@Profile("!test")
class DataInitializer implements CommandLineRunner {

    private final EventRepo repo;

    DataInitializer(EventRepo repo) {
        this.repo = repo;
    }

    @Override
    public void run(String... args) {
        if (repo.count() == 0) {
            repo.save(new Event("Concert Gnawa", "Casablanca Arena", LocalDateTime.now().plusMonths(1), 500));
            repo.save(new Event("Tech Conference", "Technopark Casablanca", LocalDateTime.now().plusMonths(2), 200));
        }
    }
}
