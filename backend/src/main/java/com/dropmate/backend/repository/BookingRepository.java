package com.dropmate.backend.repository;

import com.dropmate.backend.model.Booking;
import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    // bookings where I'm the sender, traveler or receiver, newest first
    List<Booking> findBySender_IdOrTrip_Traveler_IdOrReceiverEmailIgnoreCaseOrderByIdDesc(
            Long senderId, Long travelerId, String email);

    // how many this traveler delivered, or cancelled
    long countByTrip_Traveler_IdAndStatus(Long id, Booking.Status status);
    long countByTrip_Traveler_IdAndCancelledBy(Long id, String who);

    // average stars (empty if nobody rated yet)
    @Query("SELECT AVG(b.rating) FROM Booking b WHERE b.trip.traveler.id = :id")
    Double averageRating(Long id);

    // change status only if it is still the old one
    @Modifying
    @Query("UPDATE Booking b SET b.status = :to WHERE b.id = :id AND b.status = :from")
    int move(Long id, Booking.Status from, Booking.Status to);
}