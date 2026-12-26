package com.dropmate.backend.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity @Table(name = "payments") @Getter @Setter
public class Payment {
    public enum Status { CREATED, HELD, RELEASED, REFUNDED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne
    private Booking booking;
    private BigDecimal amount;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    @Enumerated(EnumType.STRING)
    private Status status = Status.CREATED;
}