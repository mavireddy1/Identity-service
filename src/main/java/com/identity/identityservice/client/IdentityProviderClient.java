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
 * Client for communicating with the downstream Identity Provider (IdP).
 * Wraps REST calls to the external IdP for token validation, user sync, etc.
 */
@Component
public class IdentityProviderClient {

    private static final Logger logger = LoggerFactory.getLogger(IdentityProviderClient.class);

    @Autowired
    private RestTemplate restTemplate;

    @Value("${identity.provider.base-url:http://localhost:9090}")
    private String identityProviderBaseUrl;

    @Value("${identity.provider.client-id:identity-service}")
    private String clientId;

    @Value("${identity.provider.client-secret:secret}")
    private String clientSecret;

    /**
     * Validates an access token with the downstream identity provider.
     *
     * @param token the JWT or opaque token to validate
     * @return true if the token is valid according to the IdP
     */
    public boolean validateToken(String token) {
        try {
            String url = identityProviderBaseUrl + "/auth/validate";
            HttpHeaders headers = buildHeaders();
            Map<String, String> body = new HashMap<>();
            body.put("token", token);
            body.put("clientId", clientId);

            HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            logger.warn("Token validation with IdP failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Notifies the identity provider that a new user has been registered.
     *
     * @param userId   the new user's ID
     * @param username the new user's username
     * @param email    the new user's email
     */
    public void syncUserRegistration(String userId, String username, String email) {
        try {
            String url = identityProviderBaseUrl + "/users/sync";
            HttpHeaders headers = buildHeaders();
            Map<String, String> body = new HashMap<>();
            body.put("userId", userId);
            body.put("username", username);
            body.put("email", email);
            body.put("clientId", clientId);

            HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);
            restTemplate.postForEntity(url, request, Map.class);
            logger.info("User {} synced with identity provider", userId);
        } catch (Exception e) {
            logger.warn("Failed to sync user {} with identity provider: {}", userId, e.getMessage());
        }
    }

    /**
     * Revokes all active sessions for a user in the identity provider (e.g., on password reset).
     *
     * @param userId the user whose sessions should be revoked
     */
    public void revokeUserSessions(String userId) {
        try {
            String url = identityProviderBaseUrl + "/users/" + userId + "/sessions/revoke";
            HttpHeaders headers = buildHeaders();
            HttpEntity<Void> request = new HttpEntity<>(headers);
            restTemplate.postForEntity(url, request, Map.class);
            logger.info("Sessions revoked for user {} in identity provider", userId);
        } catch (Exception e) {
            logger.warn("Failed to revoke sessions for user {}: {}", userId, e.getMessage());
        }
    }

    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBasicAuth(clientId, clientSecret);
        return headers;
    }
}
