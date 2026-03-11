package com.identity.identityservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * Client for communicating with the downstream Notification Service.
 * Handles sending email notifications such as OTP codes and password reset links.
 */
@Component
public class NotificationClient {

    private static final Logger logger = LoggerFactory.getLogger(NotificationClient.class);

    @Autowired
    private RestTemplate restTemplate;

    @Value("${notification.service.base-url:http://localhost:8081}")
    private String notificationServiceBaseUrl;

    @Value("${notification.service.api-key:notification-api-key}")
    private String apiKey;

    /**
     * Sends an OTP code via email through the notification microservice.
     *
     * @param toEmail   the recipient's email address
     * @param otpCode   the OTP code to send
     * @param username  the user's name for personalisation
     */
    public void sendEmailOtp(String toEmail, String otpCode, String username) {
        try {
            String url = notificationServiceBaseUrl + "/notifications/email/otp";
            HttpHeaders headers = buildHeaders();
            Map<String, String> body = new HashMap<>();
            body.put("to", toEmail);
            body.put("otpCode", otpCode);
            body.put("username", username);
            body.put("subject", "Your Verification Code");

            HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("Email OTP sent successfully to {}", toEmail);
            } else {
                logger.warn("Email OTP send returned non-2xx status for {}", toEmail);
            }
        } catch (Exception e) {
            logger.error("Failed to send email OTP to {}: {}", toEmail, e.getMessage());
            throw new RuntimeException("Failed to send email OTP", e);
        }
    }

    /**
     * Sends a password reset link via email through the notification microservice.
     *
     * @param toEmail    the recipient's email address
     * @param resetLink  the password reset URL
     * @param username   the user's name for personalisation
     */
    public void sendPasswordResetEmail(String toEmail, String resetLink, String username) {
        try {
            String url = notificationServiceBaseUrl + "/notifications/email/password-reset";
            HttpHeaders headers = buildHeaders();
            Map<String, String> body = new HashMap<>();
            body.put("to", toEmail);
            body.put("resetLink", resetLink);
            body.put("username", username);
            body.put("subject", "Password Reset Request");

            HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("Password reset email sent successfully to {}", toEmail);
            } else {
                logger.warn("Password reset email returned non-2xx status for {}", toEmail);
            }
        } catch (Exception e) {
            logger.error("Failed to send password reset email to {}: {}", toEmail, e.getMessage());
            throw new RuntimeException("Failed to send password reset email", e);
        }
    }

    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-API-Key", apiKey);
        return headers;
    }
}
