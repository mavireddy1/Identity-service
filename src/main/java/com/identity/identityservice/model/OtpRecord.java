package com.identity.identityservice.model;

import java.time.LocalDateTime;

public class OtpRecord {

    private String id;
    private String identifier;
    private OtpType type;
    private String otpCode;
    private boolean used;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;

    public enum OtpType {
        EMAIL, SMS
    }

    public OtpRecord() {
    }

    public OtpRecord(String id, String identifier, OtpType type,
                     String otpCode, int validityMinutes) {
        this.id = id;
        this.identifier = identifier;
        this.type = type;
        this.otpCode = otpCode;
        this.used = false;
        this.createdAt = LocalDateTime.now();
        this.expiresAt = LocalDateTime.now().plusMinutes(validityMinutes);
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public OtpType getType() {
        return type;
    }

    public void setType(OtpType type) {
        this.type = type;
    }

    public String getOtpCode() {
        return otpCode;
    }

    public void setOtpCode(String otpCode) {
        this.otpCode = otpCode;
    }

    public boolean isUsed() {
        return used;
    }

    public void setUsed(boolean used) {
        this.used = used;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }
}
