package com.ticketflow.bookingservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long eventId;

    /** Copied from event-service at booking time. */
    @Column(nullable = false)
    private String eventTitle;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private int quantity;

    /** "sub" of the token that created the booking: the only identity used to filter. */
    @Column(nullable = false, updatable = false)
    private String ownerSub;

    @Column(nullable = false)
    private BigDecimal totalPrice;

    @Column(nullable = false)
    private String status = "CONFIRMED";

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Booking() {
        // required by JPA
    }

    public Booking(Long eventId, String eventTitle, Long customerId, int quantity,
                   String ownerSub, BigDecimal totalPrice) {
        this.eventId = eventId;
        this.eventTitle = eventTitle;
        this.customerId = customerId;
        this.quantity = quantity;
        this.ownerSub = ownerSub;
        this.totalPrice = totalPrice;
    }

    public Long getId() { return id; }
    public Long getEventId() { return eventId; }
    public String getEventTitle() { return eventTitle; }
    public Long getCustomerId() { return customerId; }
    public int getQuantity() { return quantity; }
    public String getOwnerSub() { return ownerSub; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
