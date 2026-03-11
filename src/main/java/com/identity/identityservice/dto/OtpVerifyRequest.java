package com.identity.identityservice.dto;

import jakarta.validation.constraints.NotBlank;

public class OtpVerifyRequest {

    @NotBlank(message = "Identifier (email or phone) is required")
    private String identifier;

    @NotBlank(message = "OTP code is required")
    private String otpCode;

    public OtpVerifyRequest() {
    }

    public OtpVerifyRequest(String identifier, String otpCode) {
        this.identifier = identifier;
        this.otpCode = otpCode;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public String getOtpCode() {
        return otpCode;
    }

    public void setOtpCode(String otpCode) {
        this.otpCode = otpCode;
    }
}
