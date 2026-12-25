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

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final JavaMailSender mail;
    private final Map<String, String> otps = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public AuthController(UserRepository users, JavaMailSender mail) {
        this.users = users;
        this.mail = mail;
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
    public User verifyOtp(@RequestParam String email, @RequestParam String otp) {
        if (!otp.equals(otps.remove(email))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong OTP");
        }
        return users.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setEmail(email);
            return users.save(user);
        });
    }
}