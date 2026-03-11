package com.identity.identityservice.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    private PasswordUtil passwordUtil;

    @BeforeEach
    void setUp() {
        passwordUtil = new PasswordUtil();
    }

    @Test
    void hashPassword_producesNonNullHash() {
        String hash = passwordUtil.hashPassword("myPassword");
        assertNotNull(hash);
        assertTrue(hash.contains(":"), "Hash should contain salt separator ':'");
    }

    @Test
    void verifyPassword_correctPassword_returnsTrue() {
        String hash = passwordUtil.hashPassword("correct");
        assertTrue(passwordUtil.verifyPassword("correct", hash));
    }

    @Test
    void verifyPassword_wrongPassword_returnsFalse() {
        String hash = passwordUtil.hashPassword("correct");
        assertFalse(passwordUtil.verifyPassword("wrong", hash));
    }

    @Test
    void generateOtp_producesFixedLengthNumericString() {
        String otp = passwordUtil.generateOtp();
        assertNotNull(otp);
        assertEquals(6, otp.length());
        assertTrue(otp.matches("\\d{6}"), "OTP should be 6 numeric digits");
    }

    @Test
    void generateSecureToken_producesNonEmptyUrlSafeToken() {
        String token = passwordUtil.generateSecureToken();
        assertNotNull(token);
        assertFalse(token.isEmpty());
        assertFalse(token.contains("="), "Token should not contain padding '='");
    }

    @Test
    void maskPhone_masksAllButLastFourDigits() {
        String masked = passwordUtil.maskPhone("+12025550100");
        assertNotNull(masked);
        assertTrue(masked.endsWith("0100"), "Last 4 digits should be visible");
    }

    @Test
    void maskPhone_shortPhone_returnsFourStars() {
        assertEquals("****", passwordUtil.maskPhone("123"));
    }

    @Test
    void hashPassword_differentSalts_produceDifferentHashes() {
        String hash1 = passwordUtil.hashPassword("same");
        String hash2 = passwordUtil.hashPassword("same");
        assertFalse(hash1.equals(hash2), "Two hashes of the same password should differ due to random salt");
    }
}
