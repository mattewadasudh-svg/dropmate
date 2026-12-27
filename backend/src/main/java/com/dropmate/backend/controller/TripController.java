package com.dropmate.backend.controller;

import com.dropmate.backend.model.*;
import com.dropmate.backend.repository.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.locationtech.jts.geom.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/trips")
public class TripController {
    private final TripRepository trips;
    private final UserRepository users;
    private final BookingRepository bookings;
    private final GeometryFactory map = new GeometryFactory(new PrecisionModel(), 4326);

    public TripController(TripRepository trips, UserRepository users, BookingRepository bookings) {
        this.trips = trips;
        this.users = users;
        this.bookings = bookings;
    }

    record TripRequest(String fromCity, double fromLat, double fromLng,
                       String toCity, double toLat, double toLng, LocalDateTime departureTime,
                       BigDecimal availableWeightKg, BigDecimal pricePerKg, String vehicle) {}

    record TripResponse(Long id, String fromCity, String toCity, LocalDateTime departureTime,
                        BigDecimal availableWeightKg, BigDecimal pricePerKg, String vehicle,
                        String travelerName, boolean verified, Double rating,
                        long delivered, long cancelled) {}

    @PostMapping
    public TripResponse post(@AuthenticationPrincipal Jwt jwt, @RequestBody TripRequest r) {
        User user = users.findById(Long.valueOf(jwt.getSubject())).orElseThrow();
        if (!user.isAadhaarVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Verify Aadhaar first");
        }
        if (r.departureTime() == null || !r.departureTime().isAfter(LocalDateTime.now())
                || r.availableWeightKg() == null || r.availableWeightKg().signum() <= 0
                || r.pricePerKg() == null || r.pricePerKg().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid trip");
        }
        Trip t = new Trip();
        t.setTraveler(user);
        t.setFromCity(r.fromCity());
        t.setToCity(r.toCity());
        t.setRoute(map.createLineString(new Coordinate[] {
            new Coordinate(r.fromLng(), r.fromLat()),
            new Coordinate(r.toLng(), r.toLat())
        }));
        t.setDepartureTime(r.departureTime());
        t.setAvailableWeightKg(r.availableWeightKg());
        t.setPricePerKg(r.pricePerKg());
        t.setVehicle(r.vehicle());
        return view(trips.save(t));
    }

    @GetMapping("/search")
    public List<TripResponse> search(@RequestParam double pLat, @RequestParam double pLng,
                                     @RequestParam double dLat, @RequestParam double dLng,
                                     @RequestParam double weight,
                                     @RequestParam(defaultValue = "10") double km) {
        return trips.search(pLat, pLng, dLat, dLng, weight, km * 1000)
                    .stream().map(this::view).toList();
    }

    @GetMapping("/mine")
    public List<TripResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return trips.findByTraveler_IdOrderByDepartureTimeDesc(Long.valueOf(jwt.getSubject()))
                    .stream().map(this::view).toList();
    }

    private TripResponse view(Trip t) {
        User u = t.getTraveler();
        return new TripResponse(t.getId(), t.getFromCity(), t.getToCity(), t.getDepartureTime(),
            t.getAvailableWeightKg(), t.getPricePerKg(), t.getVehicle(),
            u.getName(), u.isAadhaarVerified(), bookings.averageRating(u.getId()),
            bookings.countByTrip_Traveler_IdAndStatus(u.getId(), Booking.Status.DELIVERED),
            bookings.countByTrip_Traveler_IdAndCancelledBy(u.getId(), "traveler"));
    }
}