package com.ticketflow.bookingservice.repos;

import com.ticketflow.bookingservice.entities.Booking;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepo extends JpaRepository<Booking, Long> {

    List<Booking> findByOwnerSub(String ownerSub);

    Optional<Booking> findByIdAndOwnerSub(Long id, String ownerSub);

    @Query("select coalesce(sum(b.quantity), 0) from Booking b where b.eventId = :eventId")
    long heldSeats(@Param("eventId") Long eventId);
}
