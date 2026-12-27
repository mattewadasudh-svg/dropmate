package com.dropmate.backend.repository;

import com.dropmate.backend.model.Trip;
import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface TripRepository extends JpaRepository<Trip, Long> {

    // future trip + enough space + passes near both points + right direction
    @Query(value = """
        SELECT * FROM trips
        WHERE departure_time > LOCALTIMESTAMP
          AND available_weight_kg >= :weight
          AND ST_DWithin(CAST(route AS geography),
              CAST(ST_SetSRID(ST_MakePoint(:pLng, :pLat), 4326) AS geography), :meters)
          AND ST_DWithin(CAST(route AS geography),
              CAST(ST_SetSRID(ST_MakePoint(:dLng, :dLat), 4326) AS geography), :meters)
          AND ST_LineLocatePoint(route, ST_SetSRID(ST_MakePoint(:pLng, :pLat), 4326))
            < ST_LineLocatePoint(route, ST_SetSRID(ST_MakePoint(:dLng, :dLat), 4326))
        """, nativeQuery = true)
    List<Trip> search(double pLat, double pLng, double dLat, double dLng,
                      double weight, double meters);
    List<Trip> findByTraveler_IdOrderByDepartureTimeDesc(Long id);
    // takes space only if enough is left
    @Modifying
    @Query("UPDATE Trip t SET t.availableWeightKg = t.availableWeightKg - :weight " +
           "WHERE t.id = :id AND t.availableWeightKg >= :weight")
    int reserve(Long id, java.math.BigDecimal weight);
        @Modifying
    @Query("UPDATE Trip t SET t.availableWeightKg = t.availableWeightKg + :weight WHERE t.id = :id")
    void release(Long id, java.math.BigDecimal weight);
}