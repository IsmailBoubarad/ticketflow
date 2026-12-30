package com.ticketflow.eventservice;

import com.ticketflow.eventservice.entities.Event;
import com.ticketflow.eventservice.repos.EventRepo;
import com.ticketflow.eventservice.entities.EventStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Seeds demo events so GET /api/events/1 works right after startup. */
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
            LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.HOURS);
            repo.save(new Event("Concert Gnawa", "Casablanca Arena", now.plusMonths(1), 500,
                    "Une soirée de musique gnawa avec des maâlems d'Essaouira.", new BigDecimal("150"), EventStatus.PUBLISHED));
            repo.save(new Event("Tech Conference", "Technopark Casablanca", now.plusMonths(2), 200,
                    "Conférences sur le cloud, Java et l'intelligence artificielle.", new BigDecimal("80"), EventStatus.PUBLISHED));
            repo.save(new Event("Soirée Jazz", "Théâtre Mohammed V, Rabat", now.plusDays(12), 100,
                    "Concert de jazz en quartet.", new BigDecimal("120"), EventStatus.PUBLISHED));
            repo.save(new Event("Festival en préparation", "Marrakech", now.plusMonths(4), 1000,
                    "Brouillon, non visible du public.", new BigDecimal("200"), EventStatus.DRAFT));
        }
    }
}
