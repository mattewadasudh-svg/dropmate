package com.dropmate.backend.controller;

import com.dropmate.backend.model.User;
import com.dropmate.backend.repository.UserRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import com.dropmate.backend.service.EmailService;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private record Otp(String code, Instant expires) {}

    private final UserRepository users;
    private final EmailService mail;
    private final JwtEncoder encoder;
    private final Map<String, Otp> otps = new ConcurrentHashMap<>();
    private final Map<String, List<Instant>> sent = new ConcurrentHashMap<>(); // when we sent OTPs
    private final SecureRandom random = new SecureRandom();

    public AuthController(UserRepository users, EmailService mail, JwtEncoder encoder) {
        this.users = users;
        this.mail = mail;
        this.encoder = encoder;
    }

    @PostMapping("/send-otp")
    public String sendOtp(@RequestParam String email) {
        String id = email.trim().toLowerCase();
        Instant now = Instant.now();
        boolean[] allowed = {false};

        sent.compute(id, (key, old) -> {
            List<Instant> recent = old == null ? new ArrayList<>() : new ArrayList<>(old);
            recent.removeIf(t -> t.isBefore(now.minusSeconds(3600)));      // keep last hour
            if (recent.size() < 5
                    && (recent.isEmpty() || recent.getLast().isBefore(now.minusSeconds(60)))) {
                recent.add(now);
                allowed[0] = true;
            }
            return recent;
        });
        if (!allowed[0]) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Please wait");
        }

        String code = String.valueOf(100000 + random.nextInt(900000));
        otps.put(id, new Otp(code, now.plusSeconds(300)));                 // 5 minutes

        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(id);
        msg.setSubject("Your DropMate OTP");
        msg.setText("Your OTP is " + code + ". It is valid for 5 minutes.");
        mail.sendEmail(id, "Your DropMate OTP", "Your OTP is " + code + ". It is valid for 5 minutes.");
        return "OTP sent";
    }

    @PostMapping("/verify-otp")
    public Map<String, String> verifyOtp(@RequestParam String email, @RequestParam String otp) {
        String id = email.trim().toLowerCase();
        Otp saved = otps.remove(id);                                       // one try only
        if (saved == null || Instant.now().isAfter(saved.expires()) || !saved.code().equals(otp)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong or expired OTP");
        }
        User user = users.findByEmail(id).orElseGet(() -> {
            User u = new User();
            u.setEmail(id);
            return users.save(u);
        });
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .subject(String.valueOf(user.getId()))
            .expiresAt(Instant.now().plusSeconds(86400))
            .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return Map.of("token", token);
    }
}