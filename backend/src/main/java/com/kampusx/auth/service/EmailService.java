package com.kampusx.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private final RestClient restClient;

    public EmailService(@Value("${brevo.api.key}") String apiKey) {
        HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl("https://api.brevo.com/v3")
                .defaultHeader("api-key", apiKey)
                .build();
    }

    public void sendOtpEmail(String email, String otp) {

        String content =
                "Hello,\n\n"
                        + "Your KampusX verification OTP is: " + otp + "\n\n"
                        + "This OTP is valid for 5 minutes.\n"
                        + "Please do not share this OTP with anyone.\n\n"
                        + "Regards,\n"
                        + "KampusX Team";

        Map<String, Object> body = Map.of(
                "sender", Map.of(
                        "name", "KampusX",
                        "email", "kampusx2@gmail.com"
                ),
                "to", List.of(
                        Map.of("email", email)
                ),
                "subject", "KampusX Email Verification OTP",
                "textContent", content
        );

        try {
            long startNanos = System.nanoTime();

            restClient.post()
                    .uri("/smtp/email")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();

            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
            System.out.println("Brevo OTP request accepted in " + elapsedMs + " ms");

        } catch (RestClientResponseException e) {
            // Brevo responded with an error (400, 401, 403, etc.)
            System.err.println("Brevo status: " + e.getStatusCode());
            System.err.println("Brevo body: " + e.getResponseBodyAsString());
            throw e;

        } catch (Exception e) {
            // Network problems, timeouts, DNS, etc.
            System.err.println("Brevo request failed: " + e);
            throw e;
        }
    }
}