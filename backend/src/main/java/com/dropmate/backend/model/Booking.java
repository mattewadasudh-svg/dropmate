package com.dropmate.backend.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity @Table(name = "bookings") @Getter @Setter
public class Booking {
    public enum Status { PENDING, BOOKED, IN_TRANSIT, DELIVERED, CANCELLED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne private Trip trip;
    @ManyToOne private User sender;
    private String itemCategory, itemDescription;
    private BigDecimal weightKg;
    private String receiverName, receiverPhone, receiverEmail;
    private String pickupOtp, deliveryOtp, cancelledBy;
    private Integer otpTries;
    private Integer rating;
    @Enumerated(EnumType.STRING)
    private Status status = Status.PENDING;
}