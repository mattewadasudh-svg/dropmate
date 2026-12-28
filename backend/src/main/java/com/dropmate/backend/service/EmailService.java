package com.dropmate.backend.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Value("${brevo.api.key}")
    private String apiKey;

    @Value("${brevo.sender.email}")
    private String senderEmail;

    private final HttpClient http = HttpClient.newHttpClient();

    public void sendEmail(String to, String subject, String body) {
        if (to == null || to.isBlank()) return;

        String json = """
            {
              "sender": {"name": "DropMate", "email": "%s"},
              "to": [{"email": "%s"}],
              "subject": "%s",
              "textContent": "%s"
            }
            """.formatted(
                escapeJson(senderEmail),
                escapeJson(to.trim()),
                escapeJson(subject),
                escapeJson(body)
            );

        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                .header("api-key", apiKey)
                .header("content-type", "application/json")
                .header("accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new RuntimeException("Brevo failed (" + response.statusCode() + "): " + response.body());
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to send email via Brevo", e);
        }
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}

