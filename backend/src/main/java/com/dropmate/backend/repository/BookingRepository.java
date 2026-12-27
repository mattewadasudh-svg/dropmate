package com.dropmate.backend.repository;

import com.dropmate.backend.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
            java.util.List<com.dropmate.backend.model.Booking>
        findBySender_IdOrTrip_Traveler_IdOrReceiverEmailIgnoreCaseOrderByIdDesc(Long s, Long t, String email);
        @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(
        "UPDATE Booking b SET b.status = :to WHERE b.id = :id AND b.status = :from")
    int move(Long id, com.dropmate.backend.model.Booking.Status from,
             com.dropmate.backend.model.Booking.Status to);
}
