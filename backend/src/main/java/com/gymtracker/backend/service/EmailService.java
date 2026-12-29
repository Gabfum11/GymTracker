package com.gymtracker.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Locale;
import java.util.Map;
import java.util.List;

@Service
public class EmailService {
    private final RestClient client;
    private final String apiKey;
    private final String from;
    private final MessageSource messages;

    public EmailService(RestClient.Builder builder, @Value("${app.brevo.api-key}") String apiKey,
                        @Value("${app.mail.from}") String from, MessageSource messages) {
        this.apiKey=apiKey;
        this.from=from;
        this.messages=messages;
        client=builder.baseUrl("https://api.brevo.com/v3").build();
    }

    public void sendOtp(String to, String otp, String language,String prefix) {
        Locale locale=Locale.forLanguageTag(language);
        String subject = messages.getMessage(prefix+".subject", null, locale);
        String html = "<h2>"+messages.getMessage(prefix+".title",null,locale)+"</h2>"+
                "<p>"+messages.getMessage(prefix+".message",null,locale)+"</p>"+
                "<h1>" + otp + "</h1><p>"+
                messages.getMessage(prefix+".expiration",null, locale)
                + "</p>" +
                "<p>"+messages.getMessage(prefix+".footer",null,locale)
                +"</p>";

        client.post()
                .uri("/smtp/email")
                .header("api-key", apiKey)
                .body(Map.of(
                        "sender", Map.of("email", from, "name", "GymTracker"),
                        "to", List.of(Map.of("email", to)),
                        "subject", subject,
                        "htmlContent", html))
                .retrieve() // se Brevo risponde con un errore lancia RestClientException
                .toBodilessEntity();
    }
}
