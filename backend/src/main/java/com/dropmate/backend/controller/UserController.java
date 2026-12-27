package com.dropmate.backend.controller;

import com.dropmate.backend.model.User;
import com.dropmate.backend.repository.UserRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import com.dropmate.backend.util.Verhoeff;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@RestController
public class UserController {
    private final UserRepository users;

    public UserController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/api/users/me")
    public User me(@AuthenticationPrincipal Jwt jwt) {
        return users.findById(Long.valueOf(jwt.getSubject())).orElseThrow();
    }
    @PostMapping("/api/users/me/aadhaar")
    public User verifyAadhaar(@AuthenticationPrincipal Jwt jwt, @RequestParam String number) {
        if (!number.matches("\\d{12}") || !Verhoeff.isValid(number)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid number");
        }
        User user = me(jwt);
        user.setMaskedAadhaar("XXXX-XXXX-" + number.substring(8));
        user.setAadhaarVerified(true);
        return users.save(user);
    }
    @PostMapping("/api/users/me/name")
    public User setName(@AuthenticationPrincipal Jwt jwt, @RequestParam String name) {
        User user = me(jwt);
        user.setName(name);
        return users.save(user);
    }
    @PostMapping("/api/users/me/phone")
    public User setPhone(@AuthenticationPrincipal Jwt jwt, @RequestParam String phone) {
        if (!phone.matches("[6-9]\\d{9}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid phone");
        }
        User user = me(jwt);
        user.setPhone(phone);
        return users.save(user);
    }
}
