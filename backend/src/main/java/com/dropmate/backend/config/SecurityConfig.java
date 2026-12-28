package com.dropmate.backend.config;

import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Value("${jwt.secret}")
    private String secret;

    @Bean
    SecurityFilterChain filter(HttpSecurity http) throws Exception {
        http.csrf(c -> c.disable())
            .authorizeHttpRequests(a -> a
            .requestMatchers(
                "/", "/index.html", "/assets/**", "/favicon.ico",
                "/pay.html", "/track.html", "/api/auth/**", "/error", "/ws"
            ).permitAll()
            .anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()));
        return http.build();
    }

    private SecretKeySpec key() {
        return new SecretKeySpec(secret.getBytes(), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder() {          // makes tokens
        return NimbusJwtEncoder.withSecretKey(key()).build();
    }

    @Bean
    JwtDecoder jwtDecoder() {          // checks tokens
        return NimbusJwtDecoder.withSecretKey(key()).build();
    }
}