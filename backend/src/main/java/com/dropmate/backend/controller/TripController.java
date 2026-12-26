package com.dropmate.backend.controller;

import com.dropmate.backend.model.Trip;
import com.dropmate.backend.model.User;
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
    private final GeometryFactory map = new GeometryFactory(new PrecisionModel(), 4326);

    public TripController(TripRepository trips, UserRepository users) {
        this.trips = trips;
        this.users = users;
    }

    record TripRequest(String fromCity, double fromLat, double fromLng,
                       String toCity, double toLat, double toLng,
                       LocalDateTime departureTime,
                       BigDecimal availableWeightKg, BigDecimal pricePerKg) {}

    // what we send back (no private user details)
    record TripResponse(Long id, String fromCity, String toCity, LocalDateTime departureTime,
                        BigDecimal availableWeightKg, BigDecimal pricePerKg) {
        static TripResponse of(Trip t) {
            return new TripResponse(t.getId(), t.getFromCity(), t.getToCity(),
                t.getDepartureTime(), t.getAvailableWeightKg(), t.getPricePerKg());
        }
    }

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
            new Coordinate(r.fromLng(), r.fromLat()),   // longitude comes first
            new Coordinate(r.toLng(), r.toLat())
        }));
        t.setDepartureTime(r.departureTime());
        t.setAvailableWeightKg(r.availableWeightKg());
        t.setPricePerKg(r.pricePerKg());
        return TripResponse.of(trips.save(t));
    }

    @GetMapping("/search")
    public List<TripResponse> search(@RequestParam double pLat, @RequestParam double pLng,
                                     @RequestParam double dLat, @RequestParam double dLng,
                                     @RequestParam double weight,
                                     @RequestParam(defaultValue = "10") double km) {
        return trips.search(pLat, pLng, dLat, dLng, weight, km * 1000)
                    .stream().map(TripResponse::of).toList();
    }
}