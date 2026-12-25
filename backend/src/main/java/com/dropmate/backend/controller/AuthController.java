package com.dropmate.backend.controller;

import com.dropmate.backend.model.User;
import com.dropmate.backend.repository.UserRepository;
import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final JavaMailSender mail;
    private final Map<String, String> otps = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final JwtEncoder encoder;

    public AuthController(UserRepository users, JavaMailSender mail, JwtEncoder encoder) {
        this.users = users;
        this.mail = mail;
        this.encoder = encoder;
    }

    @PostMapping("/send-otp")
    public String sendOtp(@RequestParam String email) {
        String otp = String.valueOf(100000 + random.nextInt(900000));
        otps.put(email, otp);

        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(email);
        msg.setSubject("Your DropMate OTP");
        msg.setText("Your OTP is " + otp);
        mail.send(msg);
        return "OTP sent";
    }

        @PostMapping("/verify-otp")
    public Map<String, String> verifyOtp(@RequestParam String email, @RequestParam String otp) {
        if (!otp.equals(otps.remove(email))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong OTP");
        }
        User user = users.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            return users.save(u);
        });
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .subject(String.valueOf(user.getId()))        // who you are
            .expiresAt(Instant.now().plusSeconds(86400))  // valid 1 day
            .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return Map.of("token", token);
    }
}