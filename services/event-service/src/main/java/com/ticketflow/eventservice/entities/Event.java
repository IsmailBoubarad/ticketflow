package com.ticketflow.eventservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String venue;

    @Column(nullable = false)
    private LocalDateTime date;

    @Column(nullable = false)
    private int capacity;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventStatus status;

    protected Event() {
        // required by JPA
    }

    public Event(String title, String venue, LocalDateTime date, int capacity,
                 String description, BigDecimal price, EventStatus status) {
        this.title = title;
        this.venue = venue;
        this.date = date;
        this.capacity = capacity;
        this.description = description;
        this.price = price;
        this.status = status;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getVenue() { return venue; }
    public LocalDateTime getDate() { return date; }
    public int getCapacity() { return capacity; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public EventStatus getStatus() { return status; }
}
