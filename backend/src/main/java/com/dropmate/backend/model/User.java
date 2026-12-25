package com.dropmate.backend.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "users") @Getter @Setter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @Column(unique = true)
    private String email;
    @Column(unique = true)
    private String phone;
    private boolean aadhaarVerified;
    private String maskedAadhaar;
}