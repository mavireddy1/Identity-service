package com.identity.identityservice.util;

import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Utility class for password hashing and OTP generation.
 * Uses SHA-256 with a random salt for password hashing.
 */
@Component
public class PasswordUtil {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int OTP_LENGTH = 6;

    /**
     * Hashes a plain-text password using SHA-256 with a random salt.
     *
     * @param plainPassword the plain-text password
     * @return the salted hash in the format "salt:hash" (Base64 encoded)
     */
    public String hashPassword(String plainPassword) {
        byte[] salt = new byte[16];
        SECURE_RANDOM.nextBytes(salt);
        String saltBase64 = Base64.getEncoder().encodeToString(salt);
        String hash = sha256(plainPassword + saltBase64);
        return saltBase64 + ":" + hash;
    }

    /**
     * Verifies a plain-text password against the stored salted hash.
     *
     * @param plainPassword the plain-text password to check
     * @param storedHash    the stored hash in the format "salt:hash"
     * @return true if the password matches
     */
    public boolean verifyPassword(String plainPassword, String storedHash) {
        if (storedHash == null || !storedHash.contains(":")) {
            return false;
        }
        String[] parts = storedHash.split(":", 2);
        String saltBase64 = parts[0];
        String expectedHash = parts[1];
        String actualHash = sha256(plainPassword + saltBase64);
        return MessageDigest.isEqual(expectedHash.getBytes(), actualHash.getBytes());
    }

    /**
     * Generates a random numeric OTP of the configured length.
     *
     * @return a string of {@code OTP_LENGTH} digits
     */
    public String generateOtp() {
        int bound = (int) Math.pow(10, OTP_LENGTH);
        int otp = SECURE_RANDOM.nextInt(bound);
        return String.format("%0" + OTP_LENGTH + "d", otp);
    }

    /**
     * Generates a secure random token suitable for use as a password reset token.
     *
     * @return a URL-safe Base64-encoded 32-byte random token
     */
    public String generateSecureToken() {
        byte[] tokenBytes = new byte[32];
        SECURE_RANDOM.nextBytes(tokenBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }

    /**
     * Masks all but the last 4 digits of a phone number for safe logging.
     *
     * @param phone the phone number to mask
     * @return masked representation, e.g. "****0100"
     */
    public String maskPhone(String phone) {
        if (phone == null || phone.length() < 4) {
            return "****";
        }
        return phone.substring(0, phone.length() - 4).replaceAll("\\d", "*")
                + phone.substring(phone.length() - 4);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes());
            return Base64.getEncoder().encodeToString(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
