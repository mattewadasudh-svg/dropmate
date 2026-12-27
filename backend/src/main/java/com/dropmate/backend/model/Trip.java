package com.dropmate.backend.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.locationtech.jts.geom.LineString;

@Entity @Table(name = "trips") @Getter @Setter
public class Trip {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne
    private User traveler;
    private String fromCity;
    private String toCity;
    @Column(columnDefinition = "geometry(LineString,4326)")
    private LineString route;       // the path on the map
    private LocalDateTime departureTime;
    private BigDecimal availableWeightKg;
    private BigDecimal pricePerKg;
        private String vehicle;
}
